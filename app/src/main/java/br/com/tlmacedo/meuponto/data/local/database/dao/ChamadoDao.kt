// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/ChamadoDao.kt
package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChamadoDao {

    // ── Chamados ─────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(chamado: ChamadoEntity): Long

    @Update
    suspend fun atualizar(chamado: ChamadoEntity)

    @Query("SELECT * FROM chamados ORDER BY criadoEm DESC")
    fun observarTodos(): Flow<List<ChamadoEntity>>

    @Query("SELECT * FROM chamados WHERE usuarioEmail = :usuarioEmail ORDER BY criadoEm DESC")
    fun observarTodosPorUsuario(usuarioEmail: String): Flow<List<ChamadoEntity>>

    @Query(
        """SELECT * FROM chamados WHERE status NOT IN (
            'CONCLUIDO','CANCELADO','VALIDADO','FECHADO','RESOLVIDO'
        ) ORDER BY criadoEm DESC"""
    )
    fun observarAbertos(): Flow<List<ChamadoEntity>>

    @Query("SELECT * FROM chamados WHERE id = :id")
    fun observarPorId(id: Long): Flow<ChamadoEntity?>

    @Query("SELECT * FROM chamados WHERE identificador = :identificador LIMIT 1")
    suspend fun buscarPorIdentificador(identificador: String): ChamadoEntity?

    @Query("SELECT * FROM chamados WHERE id = :id")
    suspend fun buscarPorId(id: Long): ChamadoEntity?

    @Query("UPDATE chamados SET status = :status, atualizadoEm = :atualizadoEm WHERE id = :id")
    suspend fun atualizarStatus(id: Long, status: String, atualizadoEm: String)

    @Query(
        """
        UPDATE chamados
        SET categoria = :tipo,
            severidade = :severidade,
            prioridade = :prioridade,
            area = :area,
            responsavelQA = :responsavelQA,
            responsavelDev = :responsavelDev,
            buildEncontrado = :buildEncontrado,
            buildAlvo = :buildAlvo,
            resultadoAtual = :resultadoAtual,
            resultadoEsperado = :resultadoEsperado,
            hipoteseInicial = :hipoteseInicial,
            causaRaiz = :causaRaiz,
            solucaoAplicada = :solucaoAplicada,
            criteriosAceite = :criteriosAceite,
            versaoCorrigida = :versaoCorrigida,
            resposta = :resposta,
            status = :status,
            atualizadoEm = :atualizadoEm
        WHERE id = :id
        """
    )
    suspend fun atualizarCamposQA(
        id: Long,
        tipo: String?,
        severidade: String?,
        prioridade: String,
        area: String?,
        responsavelQA: String?,
        responsavelDev: String?,
        buildEncontrado: String?,
        buildAlvo: String?,
        resultadoAtual: String?,
        resultadoEsperado: String?,
        hipoteseInicial: String?,
        causaRaiz: String?,
        solucaoAplicada: String?,
        criteriosAceite: String?,
        versaoCorrigida: String?,
        resposta: String?,
        status: String,
        atualizadoEm: String
    )

    @Query(
        """
        UPDATE chamados
        SET avaliacaoNota = :nota, avaliacaoComentario = :comentario,
            avaliadoEm = :avaliadoEm, atualizadoEm = :atualizadoEm
        WHERE id = :id
        """
    )
    suspend fun registrarAvaliacao(
        id: Long,
        nota: String,
        comentario: String?,
        avaliadoEm: String,
        atualizadoEm: String
    )

    // ── Histórico ─────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirHistorico(historico: HistoricoChamadoEntity): Long

    @Query("SELECT * FROM historico_chamados WHERE chamadoId = :chamadoId ORDER BY criadoEm ASC")
    fun observarHistorico(chamadoId: Long): Flow<List<HistoricoChamadoEntity>>

    @Query("SELECT * FROM historico_chamados WHERE chamadoId = :chamadoId ORDER BY criadoEm ASC")
    suspend fun buscarHistorico(chamadoId: Long): List<HistoricoChamadoEntity>
}
