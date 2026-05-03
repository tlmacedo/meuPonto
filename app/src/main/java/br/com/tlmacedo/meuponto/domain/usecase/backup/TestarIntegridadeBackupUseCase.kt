package br.com.tlmacedo.meuponto.domain.usecase.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject

/**
 * Verifica se um arquivo de backup é um banco de dados SQLite válido e não corrompido.
 *
 * @author Thiago
 * @since 14.2.0
 */
class TestarIntegridadeBackupUseCase @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /**
     * Tenta abrir o arquivo como um banco de dados SQLite e executa um PRAGMA quick_check.
     *
     * @param backupFilePath Caminho absoluto do arquivo a ser testado
     * @return Result indicando se o banco está íntegro
     */
    operator fun invoke(backupFilePath: String): Result<Unit> {
        val file = File(backupFilePath)
        if (!file.exists()) return Result.failure(Exception("Arquivo não encontrado"))

        return try {
            // Tenta abrir em modo leitura
            val db = SQLiteDatabase.openDatabase(
                backupFilePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            
            val cursor = db.rawQuery("PRAGMA integrity_check(1)", null)
            val result = if (cursor.moveToFirst()) {
                val status = cursor.getString(0)
                if (status.equals("ok", ignoreCase = true)) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Banco de dados corrompido: $status"))
                }
            } else {
                Result.failure(Exception("Não foi possível ler o status de integridade"))
            }
            cursor.close()
            db.close()
            result
        } catch (e: Exception) {
            Timber.e(e, "Falha no teste de integridade do backup: $backupFilePath")
            Result.failure(e)
        }
    }
}
