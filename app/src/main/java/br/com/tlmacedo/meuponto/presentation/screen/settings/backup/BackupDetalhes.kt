package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import android.content.res.Resources
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.formatarTamanho
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class BackupArquivoDetalhes(
    val manifestoOk: Boolean,
    val bancoOk: Boolean,
    val entradasZip: Int,
    val tamanhoBanco: Long,
    val tamanhoImagens: Long,
    val quantidadeImagens: Int,
    val tamanhoLogos: Long,
    val quantidadeLogos: Int,
    val tamanhoComprovantes: Long,
    val quantidadeComprovantes: Int,
    val tamanhoChamados: Long,
    val quantidadeChamados: Int,
    val quantidadeDatastore: Int,
    val empregos: Int,
    val registros: Int,
    val feriados: Int,
    val ausencias: Int,
    val fotosComprovantes: Int,
    val marcadores: Int,
    val tabelasLidas: Int,
    val erro: String? = null
) {
    companion object {
        fun erro(mensagem: String): BackupArquivoDetalhes =
            BackupArquivoDetalhes(
                manifestoOk = false,
                bancoOk = false,
                entradasZip = 0,
                tamanhoBanco = 0L,
                tamanhoImagens = 0L,
                quantidadeImagens = 0,
                tamanhoLogos = 0L,
                quantidadeLogos = 0,
                tamanhoComprovantes = 0L,
                quantidadeComprovantes = 0,
                tamanhoChamados = 0L,
                quantidadeChamados = 0,
                quantidadeDatastore = 0,
                empregos = 0,
                registros = 0,
                feriados = 0,
                ausencias = 0,
                fotosComprovantes = 0,
                marcadores = 0,
                tabelasLidas = 0,
                erro = mensagem
            )
    }
}

internal suspend fun carregarDetalhesReaisDoBackup(
    caminhoBackup: String,
    resources: Resources,
): BackupArquivoDetalhes =
    withContext(Dispatchers.IO) {
        runCatching {
            val backupFile = File(caminhoBackup)
            require(backupFile.exists() && backupFile.isFile) {
                resources.getString(R.string.backup_arquivo_de_backup_nao_encontrado)
            }

            ZipFile(backupFile).use { zip ->
                val entries = zip.entries().asSequence().toList()
                val manifestEntry = zip.getEntry("manifest/backup_manifest.txt")
                val databaseEntry = zip.getEntry("database/meuponto.db")
                    ?: throw IllegalArgumentException(resources.getString(R.string.backup_banco_database_meuponto_db_nao))

                val imagemEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("files/images/")
                }
                val logoEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("files/logos/")
                }
                val comprovanteEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("files/comprovantes/")
                }
                val chamadoEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("files/chamados/")
                }
                val datastoreEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("datastore/")
                }

                val tempDir = File(
                    backupFile.parentFile ?: File(System.getProperty("java.io.tmpdir") ?: "."),
                    ".meuponto_backup_stats_${System.currentTimeMillis()}"
                ).apply { mkdirs() }

                try {
                    val tempDb = File(tempDir, "meuponto.db")

                    zip.getInputStream(databaseEntry).use { input ->
                        tempDb.outputStream().buffered().use { output ->
                            input.copyTo(output)
                        }
                    }

                    val contagens = lerContagensDoBancoBackup(tempDb)

                    BackupArquivoDetalhes(
                        manifestoOk = manifestEntry != null,
                        bancoOk = true,
                        entradasZip = entries.size,
                        tamanhoBanco = tempDb.length(),
                        tamanhoImagens = imagemEntries.sumOf { tamanhoZipEntry(it.size) },
                        quantidadeImagens = imagemEntries.size,
                        tamanhoLogos = logoEntries.sumOf { tamanhoZipEntry(it.size) },
                        quantidadeLogos = logoEntries.size,
                        tamanhoComprovantes = comprovanteEntries.sumOf { tamanhoZipEntry(it.size) },
                        quantidadeComprovantes = comprovanteEntries.size,
                        tamanhoChamados = chamadoEntries.sumOf { tamanhoZipEntry(it.size) },
                        quantidadeChamados = chamadoEntries.size,
                        quantidadeDatastore = datastoreEntries.size,
                        empregos = contagens["empregos"] ?: 0,
                        registros = contagens["pontos"] ?: 0,
                        feriados = contagens["feriados"] ?: 0,
                        ausencias = contagens["ausencias"] ?: 0,
                        fotosComprovantes = contagens["fotos_comprovante"] ?: 0,
                        marcadores = contagens["marcadores"] ?: 0,
                        tabelasLidas = contagens.size
                    )
                } finally {
                    runCatching { tempDir.deleteRecursively() }
                }
            }
        }.getOrElse { error ->
            BackupArquivoDetalhes.erro(error.message ?: error::class.java.simpleName)
        }
    }

internal fun tamanhoZipEntry(size: Long): Long =
    if (size > 0L) size else 0L

internal fun lerContagensDoBancoBackup(databaseFile: File): Map<String, Int> {
    val tabelas = listOf(
        "empregos",
        "pontos",
        "feriados",
        "ausencias",
        "fotos_comprovante",
        "marcadores",
        "usuarios",
        "chamados",
        "historico_chamados",
        "ajustes_saldo",
        "evento_banco_horas",
        "fechamentos_periodo"
    )

    val contagens = linkedMapOf<String, Int>()
    var sqliteDatabase: SQLiteDatabase? = null

    try {
        sqliteDatabase = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )

        tabelas.forEach { tabela ->
            runCatching {
                sqliteDatabase.rawQuery("SELECT COUNT(*) FROM $tabela", null).use { cursor ->
                    if (cursor.moveToFirst()) {
                        contagens[tabela] = cursor.getInt(0)
                    }
                }
            }
        }
    } finally {
        sqliteDatabase?.close()
    }

    return contagens
}

@Composable
internal fun BackupLocalDetalhesDialog(
    backup: LocalBackupFile,
    totalBackups: Int,
    tamanhoTotalBackups: Long,
    onDismiss: () -> Unit,
    onValidar: (LocalBackupFile) -> Unit,
    onRestaurar: (LocalBackupFile) -> Unit,
    onExcluir: (LocalBackupFile) -> Unit
) {
    val recursos = LocalContext.current.resources
    var detalhes by remember(backup.caminho, backup.dataCriacao) {
        mutableStateOf<BackupArquivoDetalhes?>(null)
    }

    LaunchedEffect(backup.caminho, backup.dataCriacao) {
        detalhes = carregarDetalhesReaisDoBackup(backup.caminho, recursos)
    }

    val dataFormatada = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").format(
        Instant.ofEpochMilli(backup.dataCriacao)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
    )

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        corpoRola = false, // o corpo é uma LazyColumn
        icon = {
            Icon(
                IconesApp.Dados,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(stringResource(R.string.backup_detalhes_do_backup)) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    ThemedOutlinedSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BackupDetalheItem(stringResource(R.string.backup_arquivo), backup.nome)
                            BackupDetalheItem(stringResource(R.string.backup_data), dataFormatada)
                            BackupDetalheItem(stringResource(R.string.backup_tamanho_do_pacote), backup.tamanho.formatarTamanho())
                            BackupDetalheItem(stringResource(R.string.backup_origem), stringResource(R.string.backup_backup_interno_local))
                            BackupDetalheItem(stringResource(R.string.backup_backups_na_pasta), totalBackups.toString())
                            BackupDetalheItem(
                                stringResource(R.string.backup_tamanho_total_da_pasta),
                                tamanhoTotalBackups.formatarTamanho()
                            )
                        }
                    }
                }

                item {
                    when {
                        detalhes == null -> {
                            ThemedOutlinedSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = stringResource(R.string.backup_lendo_estatisticas_reais_do_backup),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        detalhes?.erro != null -> {
                            ThemedOutlinedSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                accentColor = MaterialTheme.colorScheme.error
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.backup_nao_foi_possivel_ler_as),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = detalhes?.erro.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        else -> {
                            BackupStatsReaisSection(detalhes = detalhes!!)
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.backup_use_validar_integridade_para_confirmar),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onValidar(backup) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(IconesApp.Informacao, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.backup_validar))
                        }

                        OutlinedButton(
                            onClick = { onRestaurar(backup) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(IconesApp.Restaurar, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.backup_restaurar))
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { onExcluir(backup) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(
                            IconesApp.LimparTudo,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.backup_excluir_backup),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.backup_fechar))
            }
        }
    )
}
