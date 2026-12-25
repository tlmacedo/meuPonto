package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.formatarTamanho

/** Quantidade de backups locais exibidos direto na seção; os demais ficam em "Ver todos". */
private const val BACKUPS_LOCAIS_VISIVEIS = 2

/**
 * Seção "Neste aparelho": os últimos backups internos ou, sem nenhum, o convite para escolher a pasta pública
 * (Download/MeuPonto). Sem essa concessão o Android não deixa listar arquivos que o app não criou.
 */
@Composable
internal fun BackupsLocaisConteudo(
    uiState: BackupUiState,
    dialogos: BackupTelaDialogos,
    onEscolherPasta: () -> Unit,
) {
    val backups = uiState.backupsLocais
    if (backups.isEmpty()) {
        ConvitePastaDeBackups(uiState.pastaPublicaConfigurada, onEscolherPasta)
        return
    }
    Column {
        backups.take(BACKUPS_LOCAIS_VISIVEIS).forEachIndexed { indice, backup ->
            // A chave prende o menu ⋮ ao arquivo: se a lista atualizar, ele não passa a agir sobre outro.
            key(backup) {
                if (indice > 0) DivisorBackup()
                val data = formatarInstanteBackup(backup.dataCriacao)
                val tamanho = backup.tamanho.formatarTamanho()
                LinhaBackupComMenu(
                    titulo = data,
                    detalhes = listOf(if (indice == 0) stringResource(R.string.backup_mais_recente, tamanho) else tamanho),
                    nomeDoMenu = stringResource(R.string.backup_backup_de, data),
                ) { fechar ->
                    ItensMenuBackupLocal(
                        backup = backup,
                        fechar = fechar,
                        onVerificar = { dialogos.backupLocalParaDetalhes = it },
                        onRestaurar = { dialogos.backupLocalParaRestaurar = it },
                        onExcluir = { dialogos.backupLocalParaExcluir = it },
                    )
                }
            }
        }
        DivisorBackup()
        BlocoBackup {
            BotaoContornadoBackup(
                texto = stringResource(R.string.backup_ver_todos, backups.size),
                onClick = { dialogos.showBackupsLocaisModal = true },
            )
            BotaoTexto(
                texto = stringResource(R.string.backup_ajuda_sobre_validacao_do_backup),
                onClick = { dialogos.showAjudaBackupsTooltip = true },
                icone = IconesApp.Informacao,
            )
            if (!uiState.pastaPublicaConfigurada) {
                TextButton(
                    onClick = onEscolherPasta,
                    colors = ButtonDefaults.textButtonColors(contentColor = acentoSecundario()),
                ) {
                    Text(stringResource(R.string.backup_usar_a_pasta_download_meuponto), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun ConvitePastaDeBackups(pastaConfigurada: Boolean, onEscolherPasta: () -> Unit) {
    BlocoBackup {
        Text(
            text = if (pastaConfigurada) {
                stringResource(R.string.backup_nenhum_backup_encontrado_na_pasta)
            } else {
                stringResource(R.string.backup_seus_backups_podem_estar_na)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        BotaoContornadoBackup(
            texto = if (pastaConfigurada) stringResource(R.string.backup_alterar_pasta_de_backups)
            else stringResource(R.string.backup_escolher_pasta_de_backups_download),
            onClick = onEscolherPasta,
            icone = IconesApp.ImportarArquivo,
        )
    }
}
