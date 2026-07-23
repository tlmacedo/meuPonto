// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/ChamadoSyncRepository.kt
package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class ChamadoSyncDiagnostico(
    val baseUrl: String?,
    val resultado: String,
    val ultimaTentativa: String?,
    val ultimoErro: String?,
)

/** Evento remoto aplicado localmente durante um ciclo de sync. */
data class ChamadoSyncEventoAplicado(
    val chamadoLocalId: Long,
    val identificador: String,
    val tipo: String,
    val statusAnterior: StatusChamado? = null,
    val statusNovo: StatusChamado? = null,
)

/**
 * Sincronização de chamados com o MeuPontoChamados-Backend:
 * outbox (upload), eventos incrementais (download) e bootstrap de legados.
 * O fluxo por ZIP continua existindo como fallback offline.
 */
interface ChamadoSyncRepository {

    /** false quando o build não tem backend configurado nem sessão de sync já registrada. */
    val habilitado: Boolean

    /** Registra o dispositivo no backend se ainda não há tokens válidos. Idempotente. */
    suspend fun garantirDispositivoRegistrado(): Result<Unit>

    /** Drena a outbox em ordem FIFO. Retorna o número de operações confirmadas. */
    suspend fun processarOutbox(): Result<Int>

    /** Busca e aplica eventos incrementais a partir do cursor salvo. */
    suspend fun sincronizarEventos(): Result<List<ChamadoSyncEventoAplicado>>

    /** Envia chamados legados sem vínculo remoto (roda uma única vez). */
    suspend fun executarBootstrapSeNecessario(): Result<Int>

    /** Reenvia payload completo e anexos pendentes de chamados já vinculados. */
    suspend fun executarResyncCompletoSeNecessario(): Result<Int>

    suspend fun enfileirarCriacao(chamadoLocalId: Long)

    suspend fun enfileirarAnexo(chamadoLocalId: Long, caminhoLocal: String)

    suspend fun enfileirarReabertura(chamadoLocalId: Long, motivo: String?)

    suspend fun enfileirarCancelamento(
        chamadoLocalId: Long,
        motivo: String?,
    )

    suspend fun sincronizarVersaoInstalada(
        chamadoLocalId: Long,
    ): Result<StatusChamado>

    /**
     * Detecta chamados cuja correção já está na build instalada e enfileira a
     * confirmação (OP_VERSAO) — usado pelos workers para o status avançar sem
     * o usuário precisar abrir o app. Retorna quantos foram enfileirados.
     */
    suspend fun enfileirarConfirmacoesDeVersaoInstalada(): Int

    suspend fun enfileirarValidacao(chamadoLocalId: Long, resolvido: Boolean, comentario: String?)

    /** Complemento do usuário: sobe como mensagem (a descrição original é imutável). */
    suspend fun enfileirarMensagem(chamadoLocalId: Long, texto: String)

    /** true se há itens na outbox aguardando envio. */
    suspend fun existePendencia(): Boolean

    /** Quantidade de operações na outbox, observável para a UI. */
    fun observarPendentes(): Flow<Int>

    /** Pendências e bloqueios pertencentes exclusivamente ao chamado aberto. */
    fun observarPendentes(chamadoLocalId: Long): Flow<Int>

    fun observarDiagnostico(): StateFlow<ChamadoSyncDiagnostico>

    /** Quantidade de chamados em status não terminal (justificam polling). */
    suspend fun contarChamadosAtivos(): Int

    /**
     * Busca o detalhe remoto de UM chamado específico e reconfere localmente
     * (inclusive `metricasJson`), independente do status — ao contrário da
     * varredura periódica, que ignora chamados já RESOLVIDO/CANCELADO. Usado
     * ao abrir a tela de detalhe para garantir métricas atualizadas mesmo em
     * chamados já fechados.
     */
    suspend fun sincronizarMetricasAgora(chamadoLocalId: Long): Result<Unit>
}
