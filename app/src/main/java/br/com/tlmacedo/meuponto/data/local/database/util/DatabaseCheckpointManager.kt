// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/util/DatabaseCheckpointManager.kt
package br.com.tlmacedo.meuponto.data.local.database.util

import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gerenciador de checkpoint WAL para garantir persistência imediata dos dados.
 *
 * O SQLite em modo WAL (Write-Ahead Logging) mantém transações em um arquivo
 * separado (.db-wal) até que um checkpoint seja executado. Este manager
 * garante que os dados sejam consolidados no arquivo principal após cada
 * operação crítica.
 *
 * @author Thiago
 * @since 9.1.0
 */
@Singleton
class DatabaseCheckpointManager internal constructor(
    private val abrirBanco: () -> SupportSQLiteDatabase
) {
    @Inject
    constructor(database: MeuPontoDatabase) : this({ database.openHelper.writableDatabase })

    companion object {
        private const val TAG = "DBCheckpoint"
    }

    /**
     * Executa checkpoint WAL de forma assíncrona.
     *
     * @param mode Modo do checkpoint (PASSIVE, FULL, RESTART, TRUNCATE)
     * @return true se o checkpoint foi executado com sucesso
     */
    suspend fun checkpoint(mode: CheckpointMode = CheckpointMode.PASSIVE): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val db = abrirBanco()
                // Para comandos PRAGMA que não retornam dados, execSQL é suficiente, 
                // mas alguns drivers exigem query/rawQuery se houver retorno ou comportamento específico.
                // Usando rawQuery para garantir compatibilidade com o que o erro SQLITE_OK sugere.
                db.query("PRAGMA wal_checkpoint(${mode.name})").use { cursor ->
                    if (cursor.moveToFirst()) {
                        Timber.tag(TAG).d("Checkpoint ${mode.name} executado com sucesso")
                        true
                    } else {
                        Timber.tag(TAG).w("Checkpoint ${mode.name} retornou cursor vazio")
                        false
                    }
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Erro ao executar checkpoint: ${e.message}")
                false
            }
        }

    /**
     * Executa checkpoint de forma síncrona.
     * ATENÇÃO: Usar apenas em IO thread.
     */
    fun checkpointSync(mode: CheckpointMode = CheckpointMode.PASSIVE): Boolean {
        return try {
            val db = abrirBanco()
            db.query("PRAGMA wal_checkpoint(${mode.name})").use { cursor ->
                if (cursor.moveToFirst()) {
                    Timber.tag(TAG).d("Checkpoint ${mode.name} (sync) executado com sucesso")
                    true
                } else {
                    Timber.tag(TAG).w("Checkpoint ${mode.name} (sync) retornou cursor vazio")
                    false
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Erro ao executar checkpoint sync: ${e.message}")
            false
        }
    }

    /**
     * Executa checkpoint com estatísticas detalhadas.
     * Útil para debug e monitoramento.
     *
     * @return Resultado com informações sobre páginas processadas
     */
    suspend fun checkpointWithStats(mode: CheckpointMode = CheckpointMode.PASSIVE): CheckpointResult =
        withContext(Dispatchers.IO) {
            try {
                val db = abrirBanco()
                val cursor = db.query("PRAGMA wal_checkpoint(${mode.name})")

                if (cursor.moveToFirst()) {
                    val blocked = cursor.getInt(0)       // 0 = sucesso, 1 = bloqueado
                    val walPages = cursor.getInt(1)      // Total de páginas no WAL
                    val checkpointed = cursor.getInt(2)  // Páginas efetivamente movidas
                    cursor.close()

                    Timber.tag(TAG)
                        .d("Checkpoint ${mode.name}: blocked=$blocked, walPages=$walPages, checkpointed=$checkpointed")

                    CheckpointResult(
                        success = blocked == 0,
                        walPages = walPages,
                        checkpointedPages = checkpointed
                    )
                } else {
                    cursor.close()
                    CheckpointResult(success = false, error = "Cursor vazio")
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Checkpoint error: ${e.message}")
                CheckpointResult(success = false, error = e.message)
            }
        }

    private val _checkpointsDeBackupOcupados = java.util.concurrent.atomic.AtomicLong(0)

    /**
     * Contador monotônico de [prepareForBackup] que ficaram bloqueados (coluna `busy` = 1 do
     * PRAGMA wal_checkpoint), cursor vazio ou exceção. Como o gerenciador é singleton e os
     * workers de backup rodam em paralelo, não existe "zerar": quem precisa saber se houve
     * bloqueio durante o seu backup captura o valor antes e compara depois. Nesse caso linhas do
     * WAL podem ter ficado fora do .db copiado; o backup segue como antes, mas não pode ser dado
     * como confirmado para a impressão digital do backup automático.
     */
    val checkpointsDeBackupOcupados: Long get() = _checkpointsDeBackupOcupados.get()

    /**
     * Prepara o banco para backup externo.
     * Executa TRUNCATE para garantir que todo conteúdo está no .db principal.
     */
    suspend fun prepareForBackup(): Boolean = withContext(Dispatchers.IO) {
        try {
            val db = abrirBanco()
            db.query("PRAGMA wal_checkpoint(${CheckpointMode.TRUNCATE.name})").use { cursor ->
                if (cursor.moveToFirst()) {
                    // Coluna 0 = busy: 1 quando o checkpoint foi bloqueado por leitor/escritor.
                    if (cursor.getInt(0) != 0) {
                        _checkpointsDeBackupOcupados.incrementAndGet()
                        Timber.tag(TAG).w("Checkpoint TRUNCATE para backup bloqueado (busy=1)")
                    } else {
                        Timber.tag(TAG).d("Checkpoint TRUNCATE executado com sucesso")
                    }
                    true
                } else {
                    _checkpointsDeBackupOcupados.incrementAndGet()
                    Timber.tag(TAG).w("Checkpoint TRUNCATE retornou cursor vazio")
                    false
                }
            }
        } catch (e: Exception) {
            _checkpointsDeBackupOcupados.incrementAndGet()
            Timber.tag(TAG).e(e, "Erro ao executar checkpoint para backup: ${e.message}")
            false
        }
    }

    /**
     * Modos de checkpoint WAL.
     *
     * - PASSIVE: Não bloqueia, faz checkpoint do que for possível (mais rápido)
     * - FULL: Bloqueia escritas até completar checkpoint de todas as páginas
     * - RESTART: Como FULL, mas reinicia o WAL do início
     * - TRUNCATE: Como RESTART, mas também trunca o arquivo WAL para zero bytes
     */
    enum class CheckpointMode {
        PASSIVE,    // Mais rápido, não bloqueia - ideal para uso após operações
        FULL,       // Garante consistência completa
        RESTART,    // Reinicia o WAL
        TRUNCATE    // Mais limpo para backups (WAL fica vazio)
    }

    /**
     * Resultado detalhado do checkpoint.
     */
    data class CheckpointResult(
        val success: Boolean,
        val walPages: Int = 0,
        val checkpointedPages: Int = 0,
        val error: String? = null
    )
}
