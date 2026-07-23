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

    @Query("SELECT * FROM chamados WHERE status IN ('ABERTO', 'PACOTE_EXPORTADO', 'ENVIADO_PARA_EQUIPE', 'AGUARDANDO_USUARIO', 'RESPONDIDO_PELO_USUARIO', 'REABERTO', 'RESOLVIDO_AGUARDANDO_VERSAO', 'AGUARDANDO_VALIDACAO_USUARIO') ORDER BY criadoEm DESC")
    fun observarAbertos(): Flow<List<ChamadoEntity>>

    @Query("SELECT * FROM chamados WHERE id = :id")
    fun observarPorId(id: Long): Flow<ChamadoEntity?>

    @Query("SELECT * FROM chamados WHERE identificador = :identificador")
    suspend fun buscarPorIdentificador(identificador: String): ChamadoEntity?

    @Query("SELECT * FROM chamados WHERE id = :id")
    suspend fun buscarPorId(id: Long): ChamadoEntity?

    @Query("UPDATE chamados SET status = :status, atualizadoEm = :atualizadoEm WHERE id = :id")
    suspend fun atualizarStatus(id: Long, status: String, atualizadoEm: String)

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

    @Query(
        """
        UPDATE chamados
        SET status = :status, resposta = :resposta, sequenciaSync = :sequenciaSync,
            atualizadoEm = :atualizadoEm, resolvidoEm = :resolvidoEm,
            solucaoDisponivelVersionName = :solucaoDisponivelVersionName,
            solucaoDisponivelVersionCode = :solucaoDisponivelVersionCode
        WHERE id = :id
    """
    )
    suspend fun aplicarRespostaImportada(
        id: Long,
        status: String,
        resposta: String,
        sequenciaSync: Int,
        atualizadoEm: String,
        resolvidoEm: String?,
        solucaoDisponivelVersionName: String?,
        solucaoDisponivelVersionCode: Int?
    )

    @Query(
        """
        SELECT * FROM chamados
        WHERE status = 'AGUARDANDO_VALIDACAO_USUARIO'
          AND solucaoDisponivelVersionCode IS NOT NULL
          AND solucaoDisponivelVersionCode <= :versionCode
          AND updateAlertadoEm IS NULL
        ORDER BY solucaoDisponivelVersionCode ASC, atualizadoEm DESC
    """
    )
    suspend fun buscarChamadosComSolucaoDisponivelNaoAlertados(versionCode: Int): List<ChamadoEntity>

    @Query(
        """
        SELECT * FROM chamados
        WHERE status IN ('RESOLVIDO_AGUARDANDO_VERSAO')
          AND solucaoDisponivelVersionCode IS NOT NULL
          AND solucaoDisponivelVersionCode <= :versionCode
        ORDER BY solucaoDisponivelVersionCode ASC, atualizadoEm DESC
    """
    )
    suspend fun buscarCorrecoesAguardandoReleaseDisponiveis(versionCode: Int): List<ChamadoEntity>

    @Query(
        """
        UPDATE chamados
        SET updateAlertadoEm = :alertadoEm, atualizadoEm = :atualizadoEm
        WHERE id IN (:ids) AND updateAlertadoEm IS NULL
    """
    )
    suspend fun marcarUpdateAlertado(ids: List<Long>, alertadoEm: String, atualizadoEm: String)

    @Query(
        """
        UPDATE chamados
        SET tokenSync = :tokenSync, sequenciaSync = :sequenciaSync, atualizadoEm = :atualizadoEm
        WHERE id = :id
    """
    )
    suspend fun atualizarTokenSync(
        id: Long,
        tokenSync: String,
        sequenciaSync: Int,
        atualizadoEm: String
    )

    // ── Sincronização com o backend ──────────────────────────────────────────

    @Query("SELECT * FROM chamados WHERE remoteId = :remoteId")
    suspend fun buscarPorRemoteId(remoteId: String): ChamadoEntity?

    @Query("SELECT * FROM chamados WHERE remoteId IS NULL ORDER BY criadoEm ASC")
    suspend fun listarSemVinculoRemoto(): List<ChamadoEntity>

    @Query("SELECT * FROM chamados WHERE remoteId IS NOT NULL AND syncStatus = 'SYNCED' ORDER BY atualizadoEm ASC")
    suspend fun listarSincronizadosComVinculoRemoto(): List<ChamadoEntity>

    @Query("SELECT * FROM chamados WHERE remoteId IS NOT NULL AND status NOT IN ('RESOLVIDO', 'CANCELADO') ORDER BY atualizadoEm ASC")
    suspend fun listarComVinculoRemoto(): List<ChamadoEntity>

    /**
     * Chamados já em status final (RESOLVIDO/CANCELADO) que ainda não têm
     * métricas de andamento sincronizadas — a varredura normal (acima) nunca
     * mais reconfere esses chamados, então esse é o único backfill de
     * [metricasJson] para eles. Some da lista assim que sincroniza uma vez.
     */
    @Query(
        "SELECT * FROM chamados WHERE remoteId IS NOT NULL AND metricasJson IS NULL " +
                "AND status IN ('RESOLVIDO', 'CANCELADO')"
    )
    suspend fun listarSemMetricas(): List<ChamadoEntity>

    @Query(
        """
        UPDATE chamados
        SET remoteId = :remoteId, codigoPublico = :codigoPublico,
            syncStatus = :syncStatus, lastSyncedAt = :lastSyncedAt
        WHERE id = :id
    """
    )
    suspend fun atualizarVinculoRemoto(
        id: Long,
        remoteId: String,
        codigoPublico: String?,
        syncStatus: String,
        lastSyncedAt: String
    )

    @Query(
        """
        UPDATE chamados
        SET remoteId = NULL, codigoPublico = NULL,
            syncStatus = :syncStatus, lastSyncedAt = NULL
        WHERE id = :id
    """
    )
    suspend fun resetarVinculoRemoto(id: Long, syncStatus: String)

    @Query("UPDATE chamados SET syncStatus = :syncStatus WHERE id = :id")
    suspend fun atualizarSyncStatus(id: Long, syncStatus: String)

    /**
     * Confirma que o chamado foi reconferido com o backend SEM alterar `atualizadoEm`.
     * Usado quando a reconciliação não encontra nenhuma mudança real — evita que a
     * lista (ordenada por atualizadoEm) reordene "sem motivo" a cada resync automático.
     */
    @Query("UPDATE chamados SET syncStatus = :syncStatus, lastSyncedAt = :lastSyncedAt WHERE id = :id")
    suspend fun confirmarReconferencia(id: Long, syncStatus: String, lastSyncedAt: String)

    /**
     * Grava a marca de verificação real de completude no backend (diagnóstico +
     * anexos confirmados via round-trip) — distinta de [confirmarReconferencia],
     * que só confirma que a chamada HTTP teve sucesso.
     */
    @Query("UPDATE chamados SET verificadoCompletoEm = :timestamp WHERE id = :id")
    suspend fun marcarVerificadoCompleto(id: Long, timestamp: String)

    @Query(
        """
        UPDATE chamados
        SET payloadCriacaoSyncJson = COALESCE(:payloadCriacaoSyncJson, payloadCriacaoSyncJson),
            versaoIntegridade = :versaoIntegridade,
            estadoIntegridade = :estadoIntegridade,
            hashPacoteMobile = :hashPacoteMobile,
            hashDiagnostico = :hashDiagnostico,
            hashEstadoRemoto = :hashEstadoRemoto,
            sequenciaRemota = :sequenciaRemota,
            estadoVerificacaoIntegridade = :estadoVerificacaoIntegridade,
            detalheVerificacaoIntegridade = :detalheVerificacaoIntegridade,
            verificadoCompletoEm = :verificadoCompletoEm,
            metricasJson = COALESCE(:metricasJson, metricasJson)
        WHERE id = :id
        """
    )
    suspend fun atualizarIntegridade(
        id: Long,
        payloadCriacaoSyncJson: String?,
        versaoIntegridade: Int?,
        estadoIntegridade: String?,
        hashPacoteMobile: String?,
        hashDiagnostico: String?,
        hashEstadoRemoto: String?,
        sequenciaRemota: Long,
        estadoVerificacaoIntegridade: String,
        detalheVerificacaoIntegridade: String?,
        verificadoCompletoEm: String?,
        metricasJson: String? = null,
    )

    @Query("SELECT COUNT(*) FROM chamados WHERE status NOT IN ('RESOLVIDO', 'CANCELADO')")
    suspend fun contarAtivos(): Int

    /**
     * Chamados que o usuário JÁ PODE testar e fechar (a correção está na build
     * instalada). Usado para limitar a 2 chamados simultâneos nesse estado;
     * aguardar publicação de versão não conta — o usuário não tem como agir.
     */
    @Query(
        """
        SELECT COUNT(*) FROM chamados
        WHERE status = 'AGUARDANDO_VALIDACAO_USUARIO'
    """
    )
    suspend fun contarAguardandoFechamento(): Int

    /** Uso em debug/testes: desfaz o vínculo remoto de todos os chamados para forçar novo bootstrap. */
    @Query(
        """
        UPDATE chamados
        SET remoteId = NULL, codigoPublico = NULL,
            syncStatus = 'LOCAL_ONLY', lastSyncedAt = NULL
    """
    )
    suspend fun resetarVinculosRemotos()

    // ── Histórico ─────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirHistorico(historico: HistoricoChamadoEntity): Long

    @Query("SELECT * FROM historico_chamados WHERE chamadoId = :chamadoId ORDER BY criadoEm DESC")
    fun observarHistorico(chamadoId: Long): Flow<List<HistoricoChamadoEntity>>

    @Query("SELECT * FROM historico_chamados ORDER BY criadoEm DESC")
    fun observarTodoHistorico(): Flow<List<HistoricoChamadoEntity>>

    @Query("SELECT * FROM historico_chamados WHERE chamadoId = :chamadoId ORDER BY criadoEm DESC")
    suspend fun buscarHistorico(chamadoId: Long): List<HistoricoChamadoEntity>

    @Query(
        """
        UPDATE chamados
        SET updateAlertadoEm = :exibidoEm,
            atualizadoEm = :exibidoEm
        WHERE id IN (:chamadoIds)
        """
    )
    suspend fun marcarAlertaSolucaoExibido(
        chamadoIds: List<Long>,
        exibidoEm: String
    )

}
