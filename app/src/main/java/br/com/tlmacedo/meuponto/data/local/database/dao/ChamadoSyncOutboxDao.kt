// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/ChamadoSyncOutboxDao.kt
package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoSyncOutboxEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChamadoSyncOutboxDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(item: ChamadoSyncOutboxEntity): Long

    @Update
    suspend fun atualizar(item: ChamadoSyncOutboxEntity)

    @Delete
    suspend fun excluir(item: ChamadoSyncOutboxEntity)

    @Query("SELECT * FROM chamado_sync_outbox WHERE estado = 'PENDING' ORDER BY id ASC")
    suspend fun listarPendentes(): List<ChamadoSyncOutboxEntity>

    @Query("SELECT * FROM chamado_sync_outbox WHERE id = :id")
    suspend fun buscarPorId(id: Long): ChamadoSyncOutboxEntity?

    @Query("SELECT * FROM chamado_sync_outbox WHERE chamadoLocalId = :chamadoLocalId ORDER BY id ASC")
    suspend fun listarPorChamado(chamadoLocalId: Long): List<ChamadoSyncOutboxEntity>

    @Query("SELECT COUNT(*) FROM chamado_sync_outbox WHERE estado = 'PENDING'")
    suspend fun contarPendentes(): Int

    @Query("SELECT COUNT(*) FROM chamado_sync_outbox WHERE estado = 'PENDING'")
    fun observarPendentes(): Flow<Int>

    @Query("SELECT COUNT(*) FROM chamado_sync_outbox WHERE chamadoLocalId = :chamadoLocalId")
    fun observarPendentesPorChamado(chamadoLocalId: Long): Flow<Int>

    @Query("UPDATE chamado_sync_outbox SET estado = 'BLOCKED_SUPPORT', conflitoRemotoId = :conflitoId, bloqueioCodigo = :codigo, ultimoErro = :erro WHERE chamadoLocalId = :chamadoLocalId")
    suspend fun bloquearPorChamado(
        chamadoLocalId: Long,
        conflitoId: String?,
        codigo: String,
        erro: String?
    )

    @Query("UPDATE chamado_sync_outbox SET estado = 'PENDING', conflitoRemotoId = NULL, bloqueioCodigo = NULL, ultimoErro = NULL WHERE chamadoLocalId = :chamadoLocalId AND estado = 'BLOCKED_SUPPORT'")
    suspend fun desbloquearPorChamado(chamadoLocalId: Long)

    @Query("DELETE FROM chamado_sync_outbox WHERE chamadoLocalId = :chamadoLocalId AND operation = :operation")
    suspend fun excluirOperacao(chamadoLocalId: Long, operation: String)

    @Query("DELETE FROM chamado_sync_outbox WHERE chamadoLocalId = :chamadoLocalId")
    suspend fun excluirPorChamado(chamadoLocalId: Long)

    @Query("DELETE FROM chamado_sync_outbox")
    suspend fun limparTodos()
}
