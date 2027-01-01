// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/BackupRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.migration.ChamadoStatusLegacyNormalizer
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.usecase.backup.ImpressaoDigitalDadosBackup
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import br.com.tlmacedo.meuponto.domain.usecase.backup.exigirNoBackup
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementação do backup completo com validação prévia, staging e rollback.
 */
@Singleton
class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MeuPontoDatabase,
    private val checkpointManager: DatabaseCheckpointManager,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
    private val preferencesRepository: PreferenciasRepository
) : BackupRepository {

    companion object {
        private const val BACKUP_PREFIX = "meuponto_back_"
        private const val LEGACY_BACKUP_PREFIX = "meuponto_backup_"
        private const val BACKUP_EXT = ".zip"

        internal const val ENTRY_DB = "database/${MeuPontoDatabase.DATABASE_NAME}"
        internal const val ENTRY_MANIFEST = "manifest/backup_manifest.txt"
        internal const val ENTRY_COMPROVANTES_ROOT = "files/comprovantes"
        internal const val ENTRY_LOGOS_ROOT = "files/logos"
        internal const val ENTRY_CHAMADOS_ROOT = "files/chamados"
        internal const val ENTRY_DATASTORE_ROOT = "datastore"

        private const val LOG_TAG = "MeuPontoBackup"
    }

    override suspend fun exportarBanco(outputStream: OutputStream): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                exportarBackupCompleto(outputStream)
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao exportar backup completo")
                Result.failure(e)
            } finally {
                runCatching { outputStream.close() }
            }
        }

    override suspend fun importarBanco(inputStream: InputStream): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                importarBackupCompleto(inputStream)
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao importar backup completo")
                Result.failure(e)
            } finally {
                runCatching { inputStream.close() }
            }
        }

    override suspend fun exportarImagens(outputStream: OutputStream): Result<Int> =
        withContext(Dispatchers.IO) {
            var count = 0
            try {
                ZipOutputStream(outputStream.buffered()).use { zip ->
                    val comprovanteDir = File(context.filesDir, "comprovantes")
                    if (comprovanteDir.exists()) {
                        comprovanteDir.walkTopDown()
                            .filter { it.isFile }
                            .forEach { file ->
                                val entryName =
                                    "comprovantes/" + file.relativeTo(comprovanteDir).invariantSeparatorsPath
                                zip.putNextEntry(ZipEntry(entryName))
                                file.inputStream().use { it.copyTo(zip) }
                                zip.closeEntry()
                                count++
                            }
                    }

                    val logosDir = File(context.filesDir, "logos")
                    if (logosDir.exists()) {
                        logosDir.walkTopDown()
                            .filter { it.isFile }
                            .forEach { file ->
                                val entryName =
                                    "logos/" + file.relativeTo(logosDir).invariantSeparatorsPath
                                zip.putNextEntry(ZipEntry(entryName))
                                file.inputStream().use { it.copyTo(zip) }
                                zip.closeEntry()
                                count++
                            }
                    }

                    zip.finish()
                }
                Result.success(count)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao exportar imagens")
                Result.failure(e)
            } finally {
                runCatching { outputStream.close() }
            }
        }

    override suspend fun importarImagens(inputStream: InputStream): Result<Int> =
        withContext(Dispatchers.IO) {
            var count = 0
            try {
                val comprovanteDir = File(context.filesDir, "comprovantes").apply { mkdirs() }
                val logosDir = File(context.filesDir, "logos").apply { mkdirs() }

                ZipInputStream(inputStream.buffered()).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val destFile = when {
                                entry.name.startsWith("comprovantes/") -> {
                                    val rel = entry.name.removePrefix("comprovantes/")
                                    File(comprovanteDir, rel).canonicalFile
                                        .takeIf { it.dentroDe(comprovanteDir) }
                                }

                                entry.name.startsWith("logos/") -> {
                                    val rel = entry.name.removePrefix("logos/")
                                    File(logosDir, rel).canonicalFile
                                        .takeIf { it.dentroDe(logosDir) }
                                }

                                else -> {
                                    File(comprovanteDir, entry.name).canonicalFile
                                        .takeIf { it.dentroDe(comprovanteDir) }
                                }
                            }

                            if (destFile != null) {
                                destFile.parentFile?.mkdirs()
                                destFile.outputStream().use { out -> zip.copyTo(out) }
                                count++
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }

                Result.success(count)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao importar imagens")
                Result.failure(e)
            } finally {
                runCatching { inputStream.close() }
            }
        }

    override suspend fun realizarBackupLocal(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val timestamp =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
            val fileName = "${BACKUP_PREFIX}${timestamp}${BACKUP_EXT}"

            // Preferência: pasta pública escolhida pelo usuário (ex.: Download/MeuPonto),
            // que sobrevive à desinstalação do app. Sem ela, cai na pasta privada.
            val pastaPublica = getPastaPublicaBackups()
            if (pastaPublica != null) {
                Timber.tag(LOG_TAG).i(
                    "backup_local_inicio arquivo=%s pasta=%s destino=publica",
                    fileName,
                    pastaPublica.uri
                )

                val documento = pastaPublica.createFile("application/zip", fileName)
                    ?: return@withContext TextoBackupLocal.ARQUIVO_PUBLICO_NAO_CRIADO.texto().comoFalha<Unit>()
                val output = context.contentResolver.openOutputStream(documento.uri)
                    ?: return@withContext TextoBackupLocal.ARQUIVO_PUBLICO_NAO_ABRIU.texto().comoFalha<Unit>()
                output.use { exportarBackupCompleto(it) }

                Timber.tag(LOG_TAG).i(
                    "backup_local_concluido arquivo=%s tamanho=%d caminho=%s",
                    fileName,
                    documento.length(),
                    documento.uri
                )
            } else {
                val folderBackups = getBackupFolder()
                if (!folderBackups.exists()) folderBackups.mkdirs()
                val backupFile = File(folderBackups, fileName)

                Timber.tag(LOG_TAG).i(
                    "backup_local_inicio arquivo=%s pasta=%s destino=privada",
                    fileName,
                    folderBackups.absolutePath
                )

                backupFile.outputStream().use { exportarBackupCompleto(it) }

                Timber.tag(LOG_TAG).i(
                    "backup_local_concluido arquivo=%s tamanho=%d caminho=%s",
                    backupFile.name,
                    backupFile.length(),
                    backupFile.absolutePath
                )
            }

            preferencesDataStore.registrarBackupRealizado(isNuvem = false)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG).e(e, "backup_local_falha motivo=%s", e.message)
            Result.failure(e)
        }
    }

    override suspend fun obterDataUltimoBackupLocal(): Long? = withContext(Dispatchers.IO) {
        try {
            obterBackupsLocais().firstOrNull()?.dataCriacao
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun obterBackupsLocais(): List<LocalBackupFile> = withContext(Dispatchers.IO) {
        try {
            val folder = getBackupFolder()

            Timber.tag(LOG_TAG).i(
                "scan_backups_locais_inicio pasta=%s existe=%s",
                folder.absolutePath,
                folder.exists()
            )

            val backupsPrivados = if (folder.exists()) {
                folder.listFiles { file -> isBackupFile(file) }
                    ?.map {
                        LocalBackupFile(
                            nome = it.name,
                            caminho = it.absolutePath,
                            tamanho = it.length(),
                            dataCriacao = it.lastModified()
                        )
                    }
                    .orEmpty()
            } else {
                emptyList()
            }

            val pastaPublica = getPastaPublicaBackups()
            val backupsPublicos = pastaPublica?.listFiles()
                ?.mapNotNull { it.toLocalBackupFile() }
                .orEmpty()

            Timber.tag(LOG_TAG).i(
                "scan_backups_publicos pasta=%s quantidade=%d",
                pastaPublica?.uri?.toString() ?: "nao_configurada",
                backupsPublicos.size
            )

            // Mescla pública + privada; em nome duplicado, vence o mais recente.
            val backups = (backupsPublicos + backupsPrivados)
                .groupBy { it.nome }
                .map { (_, iguais) -> iguais.maxBy { it.dataCriacao } }
                .sortedByDescending { it.dataCriacao }

            backups.forEach {
                Timber.tag(LOG_TAG).i(
                    "scan_backup_local_item nome=%s tamanho=%d modificado=%d caminho=%s",
                    it.nome,
                    it.tamanho,
                    it.dataCriacao,
                    it.caminho
                )
            }

            Timber.tag(LOG_TAG).i(
                "scan_backups_locais_resultado pasta=%s quantidade=%d tamanhoTotal=%d",
                folder.absolutePath,
                backups.size,
                backups.sumOf { it.tamanho }
            )

            backups
        } catch (e: Exception) {
            Timber.tag(LOG_TAG).e(e, "scan_backups_locais_falha motivo=%s", e.message)
            emptyList()
        }
    }

    override suspend fun excluirBackupLocal(nomeArquivo: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                // Procura primeiro na pasta pública (SAF), depois na privada.
                val documentoPublico = getPastaPublicaBackups()?.findFile(nomeArquivo)
                val folder = getBackupFolder()
                val file = File(folder, nomeArquivo)

                Timber.tag(LOG_TAG).i(
                    "backup_local_exclusao_inicio nome=%s publica=%s privada=%s",
                    nomeArquivo,
                    documentoPublico?.uri?.toString() ?: "nao_encontrado",
                    file.exists()
                )

                val excluiu = when {
                    documentoPublico != null && documentoPublico.exists() -> documentoPublico.delete()
                    file.exists() -> file.delete()
                    else -> false
                }

                if (excluiu) {
                    Timber.tag(LOG_TAG).i("backup_local_exclusao_concluida nome=%s", nomeArquivo)
                    verificarELimparDataStoreSeVazio()
                    Result.success(Unit)
                } else {
                    Timber.tag(LOG_TAG).w(
                        "backup_local_exclusao_falha nome=%s motivo=nao_encontrado_ou_delete_false",
                        nomeArquivo
                    )
                    TextoBackupLocal.EXCLUSAO_FALHOU.texto().comoFalha<Unit>()
                }
            } catch (e: Exception) {
                Timber.tag(LOG_TAG)
                    .e(e, "backup_local_exclusao_falha nome=%s motivo=%s", nomeArquivo, e.message)
                Result.failure(e)
            }
        }

    override suspend fun excluirTodosBackupsLocais(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            getPastaPublicaBackups()?.listFiles()
                ?.filter { it.isFile && isBackupFileName(it.name.orEmpty()) }
                ?.forEach { it.delete() }

            val folder = getBackupFolder()
            if (!folder.exists()) {
                val prefs = preferencesDataStore.preferenciasGlobais.first()
                preferencesDataStore.salvarBackup(
                    backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                    ultimoBackup = 0L
                )
                return@withContext Result.success(Unit)
            }

            folder.listFiles { file -> isBackupFile(file) }?.forEach { it.delete() }

            val prefs = preferencesDataStore.preferenciasGlobais.first()
            preferencesDataStore.salvarBackup(
                backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                ultimoBackup = 0L
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun restaurarBackupLocal(nomeArquivo: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                // Procura primeiro na pasta pública (SAF), depois na privada.
                val documentoPublico = getPastaPublicaBackups()?.findFile(nomeArquivo)
                    ?.takeIf { it.exists() && it.isFile }
                val folder = getBackupFolder()
                val backupFile = File(folder, nomeArquivo)

                Timber.tag(LOG_TAG).i(
                    "backup_local_restore_inicio nome=%s publica=%s privada=%s",
                    nomeArquivo,
                    documentoPublico?.uri?.toString() ?: "nao_encontrado",
                    backupFile.exists()
                )

                val input: InputStream = when {
                    documentoPublico != null ->
                        context.contentResolver.openInputStream(documentoPublico.uri)
                            ?: return@withContext TextoBackupLocal.ARQUIVO_NAO_ABRIU.texto().comoFalha<Unit>()

                    backupFile.exists() -> backupFile.inputStream()

                    else -> {
                        Timber.tag(LOG_TAG).w(
                            "backup_local_restore_falha nome=%s motivo=arquivo_nao_encontrado",
                            nomeArquivo
                        )
                        return@withContext TextoBackupLocal.ARQUIVO_NAO_ENCONTRADO.texto().comoFalha<Unit>()
                    }
                }

                input.use { importarBackupCompleto(it) }

                Timber.tag(LOG_TAG).i("backup_local_restore_concluido nome=%s", nomeArquivo)
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG)
                    .e(e, "backup_local_restore_falha nome=%s motivo=%s", nomeArquivo, e.message)
                Result.failure(e)
            }
        }

    private suspend fun verificarELimparDataStoreSeVazio() {
        val backups = obterBackupsLocais()
        if (backups.isEmpty()) {
            val prefs = preferencesDataStore.preferenciasGlobais.first()
            preferencesDataStore.salvarBackup(
                backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                ultimoBackup = 0L
            )
        }
    }

    private suspend fun exportarBackupCompleto(outputStream: OutputStream) {
        checkpointManager.prepareForBackup()

        val dbFile = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
        if (!dbFile.exists()) {
            throw FalhaDominio(TextoBackupLocal.ARQUIVO_DE_BANCO_NAO_ENCONTRADO.texto())
        }

        val comprovanteDir = File(context.filesDir, "comprovantes")
        val logosDir = File(context.filesDir, "logos")
        val chamadosDir = File(context.filesDir, "chamados")
        val dataStoreDir = File(context.filesDir, "datastore")

        ZipOutputStream(outputStream.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
            val manifest = buildString {
                appendLine("backup_type=meuponto_full_zip")
                appendLine("version=1")
                appendLine("database=${MeuPontoDatabase.DATABASE_NAME}")
                appendLine("includes_datastore=true")
                appendLine("includes_comprovantes=${comprovanteDir.exists()}")
                appendLine("includes_logos=${logosDir.exists()}")
                appendLine("includes_chamados=${chamadosDir.exists()}")
                appendLine("tokens_encrypted_restoration=excluded")
            }
            zip.write(manifest.toByteArray())
            zip.closeEntry()

            addFileToZip(zip, dbFile, ENTRY_DB)
            addDirectoryToZip(zip, comprovanteDir, ENTRY_COMPROVANTES_ROOT)
            addDirectoryToZip(zip, logosDir, ENTRY_LOGOS_ROOT)
            addDirectoryToZip(zip, chamadosDir, ENTRY_CHAMADOS_ROOT)
            addDirectoryToZip(zip, dataStoreDir, ENTRY_DATASTORE_ROOT)

            zip.finish()
        }
    }

    /**
     * Importa um backup completo ou banco legado usando staging e rollback.
     *
     * Nenhum arquivo oficial é apagado antes que o pacote e o banco tenham
     * sido extraídos e validados integralmente.
     */
    private suspend fun importarBackupCompleto(inputStream: InputStream) {
        val restoreRoot = File(
            context.cacheDir,
            "backup_restore_${System.currentTimeMillis()}"
        )

        val sourceFile = File(restoreRoot, "source_backup")
        val stagingRoot = File(restoreRoot, "staging")
        val rollbackRoot = File(restoreRoot, "rollback")

        restoreRoot.mkdirs()

        try {
            sourceFile.outputStream().buffered().use { output ->
                inputStream.copyTo(output)
            }

            exigirNoBackup(sourceFile.exists() && sourceFile.length() > 0L) {
                TextoBackupLocal.ARQUIVO_VAZIO.texto()
            }

            val isZip = sourceFile.inputStream().buffered().use { input ->
                val header = ByteArray(4)
                val bytesRead = input.read(header)

                bytesRead == 4 &&
                        header[0] == 'P'.code.toByte() &&
                        header[1] == 'K'.code.toByte()
            }

            stagingRoot.mkdirs()

            val stagedDb = if (isZip) {
                extrairBackupZipParaStaging(
                    sourceFile = sourceFile,
                    stagingRoot = stagingRoot
                )
            } else {
                val legacyDb = File(
                    stagingRoot,
                    "database/${MeuPontoDatabase.DATABASE_NAME}"
                )
                legacyDb.parentFile?.mkdirs()
                sourceFile.copyTo(legacyDb, overwrite = true)
                legacyDb
            }

            normalizarStatusLegadosChamados(stagedDb)
            try {
                validarBancoSQLite(stagedDb)
            } catch (e: BancoDeVersaoMaisNovaException) {
                // Mensagem própria: tentar de novo não resolve, é preciso atualizar o app.
                Timber.w("Backup recusado: banco na versão %d, app na versão %d", e.versao, e.maxima)
                throw IllegalStateException(
                    context.getString(R.string.backup_restauracao_versao_mais_nova), e
                )
            }

            /*
             * Consolida WAL/SHM antes de criar o snapshot de segurança.
             * O snapshot é criado enquanto os dados atuais ainda estão intactos.
             */
            checkpointManager.prepareForBackup()

            criarSnapshotAtual(rollbackRoot)

            var substituicaoIniciada = false

            try {
                database.close()
                substituicaoIniciada = true

                val stagingDataStore = File(stagingRoot, ENTRY_DATASTORE_ROOT)
                val restauraDataStore = stagingDataStore.isDirectory
                if (restauraDataStore) {
                    // As impressões digitais do pacote são de outro momento: descarta antes de aplicar.
                    // Gravação atômica; se falhar, o arquivo original segue íntegro (não truncado) e o
                    // problema fica registrado: as impressões antigas só causam um backup a mais ou nenhum efeito.
                    try {
                        ImpressaoDigitalDadosBackup.removerReferenciasDeBackupDoArquivo(
                            File(stagingDataStore, "meuponto_preferencias_globais.preferences_pb")
                        )
                    } catch (e: Exception) {
                        Timber.w(e, "Não foi possível descartar as referências de backup do pacote restaurado")
                    }
                }

                aplicarStaging(stagingRoot)

                /*
                 * Valida novamente o banco já instalado no destino oficial.
                 * Se qualquer cópia tiver falhado, o rollback é disparado.
                 */
                validarBancoSQLite(
                    context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
                )

                Timber.i(
                    "Backup restaurado com staging e validação. zip=%s",
                    isZip
                )

                // Impressões digitais antigas não valem para o conteúdo restaurado: o próximo
                // backup automático de cada destino deve rodar.
                if (!restauraDataStore) {
                    // Restauração só do banco: o DataStore em uso é o atual, então limpa por ele.
                    runCatching { preferencesDataStore.limparReferenciasBackup() }.onFailure {
                        Timber.w(it, "Não foi possível limpar as referências de backup após a restauração")
                    }
                }
            } catch (restoreError: Exception) {
                Timber.e(
                    restoreError,
                    "Falha durante substituição do backup. Iniciando rollback."
                )

                if (substituicaoIniciada) {
                    runCatching {
                        restaurarSnapshot(rollbackRoot)
                    }.onFailure { rollbackError ->
                        restoreError.addSuppressed(rollbackError)
                        Timber.e(
                            rollbackError,
                            "Falha crítica ao executar rollback do backup"
                        )
                    }
                }

                throw restoreError
            }
        } finally {
            runCatching {
                restoreRoot.deleteRecursively()
            }.onFailure {
                Timber.w(it, "Não foi possível limpar staging do backup")
            }
        }
    }

    /**
     * Extrai apenas entradas reconhecidas para uma área temporária.
     *
     * Caminhos absolutos e entradas com travessia são rejeitados antes que
     * qualquer arquivo oficial do aplicativo seja modificado.
     */
    private fun extrairBackupZipParaStaging(
        sourceFile: File,
        stagingRoot: File
    ): File {
        var manifestEncontrado = false
        var bancoEncontrado = false

        ZipInputStream(sourceFile.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry

            while (entry != null) {
                /*
                 * A entrada é normalizada apenas quanto ao separador.
                 * A barra inicial não é removida, pois caminhos absolutos
                 * devem ser rejeitados explicitamente pelo validador.
                 */
                val entryName = entry.name
                    .replace('\\', '/')

                validarNomeEntradaZip(entryName)

                if (!entry.isDirectory && entradaBackupPermitida(entryName)) {
                    val destination = destinoSeguro(
                        root = stagingRoot,
                        relativePath = entryName
                    )

                    destination.parentFile?.mkdirs()
                    destination.outputStream().buffered().use { output ->
                        zip.copyTo(output)
                    }

                    if (entryName == ENTRY_MANIFEST) {
                        manifestEncontrado = true
                    }

                    if (entryName == ENTRY_DB) {
                        bancoEncontrado = true
                    }
                }

                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        exigirNoBackup(manifestEncontrado) {
            TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO.texto()
        }

        exigirNoBackup(bancoEncontrado) {
            TextoBackupLocal.BANCO_NAO_ENCONTRADO_NO_BACKUP.texto()
        }

        validarManifestoBackup(
            File(stagingRoot, ENTRY_MANIFEST)
        )

        return File(stagingRoot, ENTRY_DB)
    }

    private fun entradaBackupPermitida(entryName: String): Boolean =
        entryName == ENTRY_MANIFEST ||
                entryName == ENTRY_DB ||
                entryName.startsWith("$ENTRY_COMPROVANTES_ROOT/") ||
                entryName.startsWith("$ENTRY_LOGOS_ROOT/") ||
                entryName.startsWith("$ENTRY_CHAMADOS_ROOT/") ||
                entryName.startsWith("$ENTRY_DATASTORE_ROOT/")

    /** Verdadeiro se este arquivo canônico está dentro de [dir] (com separador, sem casar pastas irmãs). */
    private fun File.dentroDe(dir: File): Boolean {
        val raiz = dir.canonicalPath
        return canonicalPath == raiz || canonicalPath.startsWith(raiz + File.separator)
    }

    /**
     * Copia o estado atual para rollback antes de qualquer remoção.
     */
    private fun criarSnapshotAtual(rollbackRoot: File) {
        rollbackRoot.mkdirs()

        val dbFile = context.getDatabasePath(
            MeuPontoDatabase.DATABASE_NAME
        )

        if (dbFile.exists()) {
            val backupDb = File(
                rollbackRoot,
                "database/${MeuPontoDatabase.DATABASE_NAME}"
            )
            backupDb.parentFile?.mkdirs()
            dbFile.copyTo(backupDb, overwrite = true)
        }

        copiarDiretorioSeExistir(
            source = File(context.filesDir, "comprovantes"),
            destination = File(rollbackRoot, ENTRY_COMPROVANTES_ROOT)
        )

        copiarDiretorioSeExistir(
            source = File(context.filesDir, "logos"),
            destination = File(rollbackRoot, ENTRY_LOGOS_ROOT)
        )

        copiarDiretorioSeExistir(
            source = File(context.filesDir, "chamados"),
            destination = File(rollbackRoot, ENTRY_CHAMADOS_ROOT)
        )

        copiarDiretorioSeExistir(
            source = File(context.filesDir, "datastore"),
            destination = File(rollbackRoot, ENTRY_DATASTORE_ROOT)
        )
    }

    private fun aplicarStaging(stagingRoot: File) {
        limparDestinosAtuais()

        val stagedDb = File(stagingRoot, ENTRY_DB)
        val targetDb = context.getDatabasePath(
            MeuPontoDatabase.DATABASE_NAME
        )

        targetDb.parentFile?.mkdirs()
        stagedDb.copyTo(targetDb, overwrite = true)

        copiarDiretorioSeExistir(
            source = File(stagingRoot, ENTRY_COMPROVANTES_ROOT),
            destination = File(context.filesDir, "comprovantes")
        )

        copiarDiretorioSeExistir(
            source = File(stagingRoot, ENTRY_LOGOS_ROOT),
            destination = File(context.filesDir, "logos")
        )

        copiarDiretorioSeExistir(
            source = File(stagingRoot, ENTRY_CHAMADOS_ROOT),
            destination = File(context.filesDir, "chamados")
        )

        copiarDiretorioSeExistir(
            source = File(stagingRoot, ENTRY_DATASTORE_ROOT),
            destination = File(context.filesDir, "datastore")
        )
    }

    private fun restaurarSnapshot(rollbackRoot: File) {
        limparDestinosAtuais()

        val backupDb = File(
            rollbackRoot,
            "database/${MeuPontoDatabase.DATABASE_NAME}"
        )

        if (backupDb.exists()) {
            val targetDb = context.getDatabasePath(
                MeuPontoDatabase.DATABASE_NAME
            )
            targetDb.parentFile?.mkdirs()
            backupDb.copyTo(targetDb, overwrite = true)
        }

        copiarDiretorioSeExistir(
            source = File(rollbackRoot, ENTRY_COMPROVANTES_ROOT),
            destination = File(context.filesDir, "comprovantes")
        )

        copiarDiretorioSeExistir(
            source = File(rollbackRoot, ENTRY_LOGOS_ROOT),
            destination = File(context.filesDir, "logos")
        )

        copiarDiretorioSeExistir(
            source = File(rollbackRoot, ENTRY_CHAMADOS_ROOT),
            destination = File(context.filesDir, "chamados")
        )

        copiarDiretorioSeExistir(
            source = File(rollbackRoot, ENTRY_DATASTORE_ROOT),
            destination = File(context.filesDir, "datastore")
        )
    }

    private fun limparDestinosAtuais() {
        val dbFile = context.getDatabasePath(
            MeuPontoDatabase.DATABASE_NAME
        )

        listOf(
            dbFile,
            File(dbFile.path + "-wal"),
            File(dbFile.path + "-shm")
        ).forEach { file ->
            if (file.exists() && !file.delete()) {
                throw FalhaDominio(
                    TextoBackupLocal.REMOCAO_FALHOU.texto(file.name)
                )
            }
        }

        listOf(
            File(context.filesDir, "comprovantes"),
            File(context.filesDir, "logos"),
            File(context.filesDir, "chamados"),
            File(context.filesDir, "datastore")
        ).forEach { directory ->
            if (
                directory.exists() &&
                !directory.deleteRecursively()
            ) {
                throw FalhaDominio(
                    TextoBackupLocal.REMOCAO_FALHOU.texto(directory.name)
                )
            }
        }
    }

    private fun copiarDiretorioSeExistir(
        source: File,
        destination: File
    ) {
        if (!source.exists()) {
            return
        }

        destination.parentFile?.mkdirs()

        val copied = source.copyRecursively(
            target = destination,
            overwrite = true
        )

        exigirNoBackup(copied) {
            TextoBackupLocal.COPIA_DE_DIRETORIO_FALHOU.texto(source.absolutePath)
        }
    }

    private fun addFileToZip(zip: ZipOutputStream, file: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { it.copyTo(zip) }
        zip.closeEntry()
    }

    private fun addDirectoryToZip(zip: ZipOutputStream, directory: File, entryRoot: String) {
        if (!directory.exists()) return

        directory.walkTopDown()
            .filter { it.isFile }
            .forEach { file ->
                val relative = file.relativeTo(directory).invariantSeparatorsPath
                val entryName = "$entryRoot/$relative"
                zip.putNextEntry(ZipEntry(entryName))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
    }

    private fun isBackupFile(file: File): Boolean =
        file.isFile && isBackupFileName(file.name)

    private fun isBackupFileName(name: String): Boolean =
        (name.startsWith(BACKUP_PREFIX) && name.endsWith(BACKUP_EXT)) ||
                (name.startsWith(LEGACY_BACKUP_PREFIX) && name.endsWith(".db"))

    /**
     * Pasta pública escolhida pelo usuário para os backups internos (ex.:
     * Download/MeuPonto), acessada via SAF com permissão persistida. Retorna
     * null se o usuário ainda não escolheu a pasta ou se a permissão foi
     * revogada (ex.: pasta apagada, "limpar acesso" nas configurações do Android).
     */
    private suspend fun getPastaPublicaBackups(): DocumentFile? {
        val uriString = preferencesDataStore.preferenciasGlobais.first().backupPastaPublicaUri
            ?: return null
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null

        val permissaoValida = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isReadPermission && it.isWritePermission
        }
        if (!permissaoValida) {
            Timber.tag(LOG_TAG).w("pasta_publica_permissao_invalida uri=%s", uriString)
            return null
        }

        val pasta = DocumentFile.fromTreeUri(context, uri)
        return if (pasta != null && pasta.isDirectory && pasta.canRead()) pasta else null
    }

    private fun DocumentFile.toLocalBackupFile(): LocalBackupFile? {
        val nome = name ?: return null
        if (!isFile || !isBackupFileName(nome)) return null
        return LocalBackupFile(
            nome = nome,
            caminho = uri.toString(),
            tamanho = length(),
            dataCriacao = lastModified()
        )
    }

    private suspend fun getBackupFolder(): File {
        val empregoId = preferencesRepository.obterEmpregoAtivoId() ?: 0L
        val emprego = database.empregoDao().buscarPorId(empregoId)
        val hashEmprego =
            (emprego?.apelido ?: emprego?.nome ?: "default").hashCode().toString(16).take(10)

        val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: context.getExternalFilesDir(null)
            ?: context.filesDir

        val targetFolder = File(downloadsDir, textoTecnico("Meu Ponto/$hashEmprego/backups"))

        Timber.tag(LOG_TAG).i(
            "backup_folder_resolvido empregoId=%d hash=%s downloadsDir=%s target=%s existe=%s",
            empregoId,
            hashEmprego,
            downloadsDir.absolutePath,
            targetFolder.absolutePath,
            targetFolder.exists()
        )

        // Migra backups gerados antes do chamado, quando a pasta ficava na raiz externa privada.
        // A migração é conservadora: copia apenas arquivos de backup ainda inexistentes no novo destino.
        val legacyFolder = File(context.getExternalFilesDir(null), textoTecnico("Meu Ponto/$hashEmprego/backups"))
        if (legacyFolder.absolutePath != targetFolder.absolutePath && legacyFolder.exists()) {
            targetFolder.mkdirs()
            val legacyFiles = legacyFolder.listFiles { file -> isBackupFile(file) }.orEmpty()

            Timber.tag(LOG_TAG).i(
                "backup_migracao_legado_inicio origem=%s destino=%s arquivos=%d",
                legacyFolder.absolutePath,
                targetFolder.absolutePath,
                legacyFiles.size
            )

            legacyFiles.forEach { source ->
                val destination = File(targetFolder, source.name)
                if (!destination.exists()) {
                    source.copyTo(destination, overwrite = false)
                    Timber.tag(LOG_TAG).i(
                        "backup_migracao_legado_copiado nome=%s tamanho=%d",
                        source.name,
                        source.length()
                    )
                } else {
                    Timber.tag(LOG_TAG).i(
                        "backup_migracao_legado_ignorado nome=%s motivo=destino_ja_existe",
                        source.name
                    )
                }
            }
        }

        return targetFolder
    }
}

// Validações do pacote, usadas pela restauração de hoje e pelo preparo da restauração na abertura (C-122).

internal fun validarNomeEntradaZip(entryName: String) {
    val parts = entryName
        .split('/')
        .filter { it.isNotBlank() }

    exigirNoBackup(entryName.isNotBlank()) {
        TextoBackupLocal.ENTRADA_VAZIA.texto()
    }

    exigirNoBackup(!entryName.startsWith("/")) {
        TextoBackupLocal.ENTRADA_ABSOLUTA.texto(entryName)
    }

    exigirNoBackup(".." !in parts) {
        TextoBackupLocal.ENTRADA_INSEGURA.texto(entryName)
    }
}

internal fun destinoSeguro(
    root: File,
    relativePath: String
): File {
    val canonicalRoot = root.canonicalFile
    val destination = File(canonicalRoot, relativePath).canonicalFile

    exigirNoBackup(
        destination.path == canonicalRoot.path ||
                destination.path.startsWith(
                    canonicalRoot.path + File.separator
                )
    ) {
        TextoBackupLocal.ENTRADA_FORA_DO_DIRETORIO.texto(relativePath)
    }

    return destination
}

internal fun validarManifestoBackup(manifestFile: File) {
    exigirNoBackup(manifestFile.exists()) {
        TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO.texto()
    }

    validarManifestoBackup(manifestFile.readLines())
}

/** O mesmo, com o manifesto já lido: o preparo da restauração não o grava em disco (C-122). */
internal fun validarManifestoBackup(linhas: List<String>) {
    val values = linhas
        .mapNotNull { line ->
            val separator = line.indexOf('=')
            if (separator <= 0) {
                null
            } else {
                line.substring(0, separator).trim() to
                        line.substring(separator + 1).trim()
            }
        }
        .toMap()

    exigirNoBackup(values["backup_type"] == "meuponto_full_zip") {
        TextoBackupLocal.TIPO_INCOMPATIVEL.texto()
    }

    val version = values["version"]?.toIntOrNull()
        ?: throw FalhaDominio(
            TextoBackupLocal.VERSAO_AUSENTE_OU_INVALIDA.texto()
        )

    exigirNoBackup(version in 1..1) {
        TextoBackupLocal.VERSAO_NAO_SUPORTADA.texto(version)
    }

    exigirNoBackup(
        values["database"] == MeuPontoDatabase.DATABASE_NAME
    ) {
        TextoBackupLocal.BANCO_DO_MANIFESTO_INCOMPATIVEL.texto()
    }
}

internal fun normalizarStatusLegadosChamados(databaseFile: File) {
    var sqliteDatabase: SQLiteDatabase? = null
    try {
        sqliteDatabase = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE,
        )
        ChamadoStatusLegacyNormalizer.normalize(sqliteDatabase)
    } finally {
        sqliteDatabase?.close()
    }
}

/**
 * Abre o banco em modo somente leitura e executa verificação nativa.
 * Usada pela restauração local e pela restauração da nuvem.
 */
/** O banco do pacote foi gravado por um app mais novo: abri-lo aqui faria o Room apagar as tabelas. */
internal class BancoDeVersaoMaisNovaException(val versao: Int, val maxima: Int) :
    IllegalArgumentException()

internal fun validarBancoSQLite(databaseFile: File) {
    exigirNoBackup(databaseFile.exists() && databaseFile.length() > 0L) {
        TextoBackupLocal.BANCO_AUSENTE_OU_VAZIO.texto()
    }

    var sqliteDatabase: SQLiteDatabase? = null

    try {
        sqliteDatabase = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )

        // O Room está configurado para apagar tudo ao abrir um banco de versão maior que a dele
        // (downgrade destrutivo). Um banco sem versão (0) não foi criado pelo app.
        val versao = sqliteDatabase.version
        val maxima = MeuPontoDatabase.MIGRATIONS.maxOf { it.endVersion }
        if (versao > maxima) throw BancoDeVersaoMaisNovaException(versao, maxima)
        require(versao >= 1) { "user_version=$versao" }

        sqliteDatabase.rawQuery(
            "PRAGMA integrity_check(1)",
            null
        ).use { cursor ->
            exigirNoBackup(cursor.moveToFirst()) {
                TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA.texto()
            }

            val status = cursor.getString(0)

            exigirNoBackup(status.equals("ok", ignoreCase = true)) {
                TextoBackupLocal.BANCO_CORROMPIDO.texto(status)
            }
        }
    } finally {
        sqliteDatabase?.close()
    }
}
