package br.com.tlmacedo.meuponto.domain.usecase.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.util.zip.ZipException
import java.util.zip.ZipFile
import javax.inject.Inject

/**
 * Valida a integridade de um backup local sem restaurá-lo.
 *
 * O backup atual do Meu Ponto é um ZIP completo, contendo manifesto e banco em /database.
 * Mantemos também a validação de banco SQLite direto para compatibilidade com backups legados.
 * Aceita tanto caminho de arquivo quanto `content://` URI (backups na pasta pública
 * via SAF) — neste caso o conteúdo é copiado para um temp em cache durante a validação.
 */
class TestarIntegridadeBackupUseCase @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend operator fun invoke(backupFilePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val isContentUri = backupFilePath.startsWith("content://")
            var tempCopy: File? = null

            val file = if (isContentUri) {
                // Preserva a extensão original (zip atual ou .db legado) para a
                // validação escolher o caminho certo.
                val extensao = backupFilePath.substringAfterLast('.', "zip")
                    .takeWhile { it.isLetterOrDigit() }
                    .ifBlank { "zip" }
                val temp = File(
                    context.cacheDir,
                    "meuponto_backup_check_${System.currentTimeMillis()}.$extensao"
                )
                val copiado = runCatching {
                    context.contentResolver.openInputStream(Uri.parse(backupFilePath))
                        ?.use { input ->
                            temp.outputStream().buffered().use { output -> input.copyTo(output) }
                        } != null
                }.getOrDefault(false)

                if (!copiado) {
                    runCatching { temp.delete() }
                    return@withContext TextoBackupLocal.LEITURA_DA_PASTA_PUBLICA_FALHOU.texto().comoFalha<Unit>()
                }
                tempCopy = temp
                temp
            } else {
                File(backupFilePath)
            }

            Timber.tag(LOG_TAG).i(
                "validacao_iniciada caminho=%s existe=%s arquivo=%s tamanho=%d",
                backupFilePath,
                file.exists(),
                file.isFile,
                if (file.exists()) file.length() else -1L
            )

            runCatching {
                validarArquivoBase(file)

                if (file.extension.equals("zip", ignoreCase = true)) {
                    validarBackupZipCompleto(file)
                } else {
                    validarBancoSQLite(file)
                }

                Timber.tag(LOG_TAG).i(
                    "validacao_concluida sucesso=true nome=%s tamanho=%d",
                    file.name,
                    file.length()
                )
            }.onFailure { error ->
                Timber.tag(LOG_TAG).e(
                    error,
                    "validacao_concluida sucesso=false nome=%s tamanho=%d motivo=%s",
                    file.name,
                    if (file.exists()) file.length() else -1L,
                    error.message ?: error::class.java.simpleName
                )
            }.also {
                tempCopy?.let { temp -> runCatching { temp.delete() } }
            }
        }

    private fun validarArquivoBase(file: File) {
        exigirNoBackup(file.exists()) { TextoBackupLocal.ARQUIVO_NAO_ENCONTRADO_NO_ARMAZENAMENTO.texto() }
        exigirNoBackup(file.isFile) { TextoBackupLocal.CAMINHO_NAO_E_ARQUIVO.texto() }
        exigirNoBackup(file.length() > 0L) { TextoBackupLocal.ARQUIVO_ESTA_VAZIO.texto() }
    }

    private fun validarBackupZipCompleto(file: File) {
        try {
            ZipFile(file).use { zip ->
                val entries = zip.entries().asSequence().toList()

                Timber.tag(LOG_TAG).i(
                    "zip_scan nome=%s entradas=%d tamanho=%d",
                    file.name,
                    entries.size,
                    file.length()
                )

                exigirNoBackup(entries.isNotEmpty()) { TextoBackupLocal.ZIP_SEM_ENTRADAS.texto() }

                val manifestEntry = zip.getEntry(ENTRY_MANIFEST)
                    ?: throw FalhaDominio(TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO.texto())

                val databaseEntry = zip.getEntry(ENTRY_DB)
                    ?: throw FalhaDominio(TextoBackupLocal.BANCO_NAO_ENCONTRADO_NO_BACKUP.texto())

                val manifestValues =
                    zip.getInputStream(manifestEntry).bufferedReader().useLines { lines ->
                        lines.mapNotNull { line ->
                            val separator = line.indexOf('=')
                            if (separator <= 0) {
                                null
                            } else {
                                line.substring(0, separator).trim() to
                                        line.substring(separator + 1).trim()
                            }
                        }.toMap()
                    }

                Timber.tag(LOG_TAG).i(
                    "manifesto_lido nome=%s backup_type=%s version=%s database=%s",
                    file.name,
                    manifestValues["backup_type"],
                    manifestValues["version"],
                    manifestValues["database"]
                )

                exigirNoBackup(manifestValues["backup_type"] == "meuponto_full_zip") {
                    TextoBackupLocal.TIPO_INCOMPATIVEL.texto()
                }

                val version = manifestValues["version"]?.toIntOrNull()
                    ?: throw FalhaDominio(TextoBackupLocal.VERSAO_AUSENTE_OU_INVALIDA.texto())

                exigirNoBackup(version in 1..1) { TextoBackupLocal.VERSAO_NAO_SUPORTADA.texto(version) }

                exigirNoBackup(manifestValues["database"] == MeuPontoDatabase.DATABASE_NAME) {
                    TextoBackupLocal.BANCO_DO_MANIFESTO_INCOMPATIVEL.texto()
                }

                exigirNoBackup(databaseEntry.size != 0L) {
                    TextoBackupLocal.BANCO_NO_ZIP_VAZIO.texto()
                }

                validarBancoZipExtraido(file, zip, databaseEntry)
            }
        } catch (e: ZipException) {
            throw FalhaDominio(TextoBackupLocal.ZIP_INVALIDO.texto(), e)
        }
    }

    private fun validarBancoZipExtraido(
        sourceFile: File,
        zip: ZipFile,
        databaseEntry: java.util.zip.ZipEntry
    ) {
        val baseTempDir = sourceFile.parentFile
            ?: File(System.getProperty("java.io.tmpdir") ?: ".")
        val tempDir = File(baseTempDir, ".meuponto_backup_check_${System.currentTimeMillis()}")
            .apply { mkdirs() }

        try {
            val tempDb = File(tempDir, MeuPontoDatabase.DATABASE_NAME)

            zip.getInputStream(databaseEntry).use { input ->
                tempDb.outputStream().buffered().use { output ->
                    input.copyTo(output)
                }
            }

            Timber.tag(LOG_TAG).i(
                "sqlite_extraido_para_validacao origem=%s tamanhoExtraido=%d",
                sourceFile.name,
                tempDb.length()
            )

            validarBancoSQLite(tempDb)
        } finally {
            runCatching { tempDir.deleteRecursively() }
                .onFailure { cleanupError ->
                    Timber.tag(LOG_TAG).w(
                        cleanupError,
                        "falha_limpeza_temp_validacao pasta=%s",
                        tempDir.absolutePath
                    )
                }
        }
    }

    private fun validarBancoSQLite(databaseFile: File) {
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

            sqliteDatabase.rawQuery("PRAGMA integrity_check(1)", null).use { cursor ->
                exigirNoBackup(cursor.moveToFirst()) {
                    TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA.texto()
                }

                val status = cursor.getString(0)
                exigirNoBackup(status.equals("ok", ignoreCase = true)) {
                    TextoBackupLocal.BANCO_CORROMPIDO.texto(status)
                }
            }

            Timber.tag(LOG_TAG).i(
                "sqlite_integrity_check_ok arquivo=%s tamanho=%d",
                databaseFile.name,
                databaseFile.length()
            )
        } finally {
            sqliteDatabase?.close()
        }
    }

    private companion object {
        const val LOG_TAG = "MeuPontoBackup"
        const val ENTRY_DB = "database/${MeuPontoDatabase.DATABASE_NAME}"
        const val ENTRY_MANIFEST = "manifest/backup_manifest.txt"
    }
}
