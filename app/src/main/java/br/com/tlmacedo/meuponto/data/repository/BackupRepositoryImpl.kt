// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/BackupRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.BufferedInputStream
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

        private const val ENTRY_DB = "database/${MeuPontoDatabase.DATABASE_NAME}"
        private const val ENTRY_MANIFEST = "manifest/backup_manifest.txt"
        private const val ENTRY_COMPROVANTES_ROOT = "files/comprovantes"
        private const val ENTRY_LOGOS_ROOT = "files/logos"
        private const val ENTRY_DATASTORE_ROOT = "datastore"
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
                                        .takeIf { it.canonicalPath.startsWith(comprovanteDir.canonicalPath) }
                                }

                                entry.name.startsWith("logos/") -> {
                                    val rel = entry.name.removePrefix("logos/")
                                    File(logosDir, rel).canonicalFile
                                        .takeIf { it.canonicalPath.startsWith(logosDir.canonicalPath) }
                                }

                                else -> {
                                    File(comprovanteDir, entry.name).canonicalFile
                                        .takeIf { it.canonicalPath.startsWith(comprovanteDir.canonicalPath) }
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
            val folderBackups = getBackupFolder()
            if (!folderBackups.exists()) folderBackups.mkdirs()

            val timestamp =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
            val fileName = "${BACKUP_PREFIX}${timestamp}${BACKUP_EXT}"
            val backupFile = File(folderBackups, fileName)

            backupFile.outputStream().use { exportarBackupCompleto(it) }

            preferencesDataStore.registrarBackupRealizado(isNuvem = false)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao realizar backup local completo")
            Result.failure(e)
        }
    }

    override suspend fun obterDataUltimoBackupLocal(): Long? = withContext(Dispatchers.IO) {
        try {
            val folder = getBackupFolder()
            if (!folder.exists()) return@withContext null

            folder.listFiles { file -> isBackupFile(file) }
                ?.maxByOrNull { it.lastModified() }
                ?.lastModified()
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun obterBackupsLocais(): List<LocalBackupFile> = withContext(Dispatchers.IO) {
        try {
            val folder = getBackupFolder()
            if (!folder.exists()) return@withContext emptyList()

            folder.listFiles { file -> isBackupFile(file) }
                ?.map {
                    LocalBackupFile(
                        nome = it.name,
                        caminho = it.absolutePath,
                        tamanho = it.length(),
                        dataCriacao = it.lastModified()
                    )
                }
                ?.sortedByDescending { it.dataCriacao }
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun excluirBackupLocal(nomeArquivo: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val folder = getBackupFolder()
                val file = File(folder, nomeArquivo)
                if (file.exists() && file.delete()) {
                    verificarELimparDataStoreSeVazio()
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Arquivo não encontrado ou erro ao excluir"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun excluirTodosBackupsLocais(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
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
                val folder = getBackupFolder()
                val backupFile = File(folder, nomeArquivo)
                if (!backupFile.exists()) {
                    return@withContext Result.failure(Exception("Arquivo de backup não encontrado"))
                }

                backupFile.inputStream().use { input ->
                    importarBackupCompleto(input)
                }
                Result.success(Unit)
            } catch (e: Exception) {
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
            throw IllegalStateException("Arquivo de banco não encontrado")
        }

        val comprovanteDir = File(context.filesDir, "comprovantes")
        val logosDir = File(context.filesDir, "logos")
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
                appendLine("tokens_encrypted_restoration=excluded")
            }
            zip.write(manifest.toByteArray())
            zip.closeEntry()

            addFileToZip(zip, dbFile, ENTRY_DB)
            addDirectoryToZip(zip, comprovanteDir, ENTRY_COMPROVANTES_ROOT)
            addDirectoryToZip(zip, logosDir, ENTRY_LOGOS_ROOT)
            addDirectoryToZip(zip, dataStoreDir, ENTRY_DATASTORE_ROOT)

            zip.finish()
        }
    }

    private suspend fun importarBackupCompleto(inputStream: InputStream) {
        val buffered = BufferedInputStream(inputStream)
        buffered.mark(8)
        val header = ByteArray(4)
        val bytesRead = buffered.read(header)
        buffered.reset()

        val isZip = bytesRead == 4 &&
                header[0] == 'P'.code.toByte() &&
                header[1] == 'K'.code.toByte()

        if (!isZip) {
            importarBancoLegadoDb(buffered)
            return
        }

        database.close()

        val dbFile = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
        val walFile = File(dbFile.path + "-wal")
        val shmFile = File(dbFile.path + "-shm")

        val comprovanteDir = File(context.filesDir, "comprovantes")
        val logosDir = File(context.filesDir, "logos")
        val dataStoreDir = File(context.filesDir, "datastore")

        if (dbFile.exists()) dbFile.delete()
        if (walFile.exists()) walFile.delete()
        if (shmFile.exists()) shmFile.delete()
        if (comprovanteDir.exists()) comprovanteDir.deleteRecursively()
        if (logosDir.exists()) logosDir.deleteRecursively()
        if (dataStoreDir.exists()) dataStoreDir.deleteRecursively()

        comprovanteDir.mkdirs()
        logosDir.mkdirs()
        dataStoreDir.mkdirs()
        dbFile.parentFile?.mkdirs()

        ZipInputStream(buffered).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    when {
                        entry.name == ENTRY_DB -> {
                            dbFile.outputStream().use { out -> zip.copyTo(out) }
                        }

                        entry.name.startsWith("$ENTRY_COMPROVANTES_ROOT/") -> {
                            val rel = entry.name.removePrefix("$ENTRY_COMPROVANTES_ROOT/")
                            val destFile = File(comprovanteDir, rel).canonicalFile
                            if (destFile.canonicalPath.startsWith(comprovanteDir.canonicalPath)) {
                                destFile.parentFile?.mkdirs()
                                destFile.outputStream().use { out -> zip.copyTo(out) }
                            }
                        }

                        entry.name.startsWith("$ENTRY_LOGOS_ROOT/") -> {
                            val rel = entry.name.removePrefix("$ENTRY_LOGOS_ROOT/")
                            val destFile = File(logosDir, rel).canonicalFile
                            if (destFile.canonicalPath.startsWith(logosDir.canonicalPath)) {
                                destFile.parentFile?.mkdirs()
                                destFile.outputStream().use { out -> zip.copyTo(out) }
                            }
                        }

                        entry.name.startsWith("$ENTRY_DATASTORE_ROOT/") -> {
                            val rel = entry.name.removePrefix("$ENTRY_DATASTORE_ROOT/")
                            val destFile = File(dataStoreDir, rel).canonicalFile
                            if (destFile.canonicalPath.startsWith(dataStoreDir.canonicalPath)) {
                                destFile.parentFile?.mkdirs()
                                destFile.outputStream().use { out -> zip.copyTo(out) }
                            }
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }

    private fun importarBancoLegadoDb(inputStream: InputStream) {
        database.close()

        val dbFile = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
        val walFile = File(dbFile.path + "-wal")
        val shmFile = File(dbFile.path + "-shm")

        if (walFile.exists()) walFile.delete()
        if (shmFile.exists()) shmFile.delete()

        dbFile.outputStream().use { output ->
            inputStream.copyTo(output)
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

    private fun isBackupFile(file: File): Boolean {
        val name = file.name
        return file.isFile && (
                (name.startsWith(BACKUP_PREFIX) && name.endsWith(BACKUP_EXT)) ||
                        (name.startsWith(LEGACY_BACKUP_PREFIX) && name.endsWith(".db"))
                )
    }

    private suspend fun getBackupFolder(): File {
        val empregoId = preferencesRepository.obterEmpregoAtivoId() ?: 0L
        val emprego = database.empregoDao().buscarPorId(empregoId)
        val hashEmprego =
            (emprego?.apelido ?: emprego?.nome ?: "default").hashCode().toString(16).take(10)

        return File(context.getExternalFilesDir(null), "Meu Ponto/$hashEmprego/backups")
    }
}
