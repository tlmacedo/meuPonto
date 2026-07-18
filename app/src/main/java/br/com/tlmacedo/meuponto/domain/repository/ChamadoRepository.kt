// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/ChamadoRepository.kt
package br.com.tlmacedo.meuponto.domain.repository

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.chamado.AvaliacaoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import kotlinx.coroutines.flow.Flow

interface ChamadoRepository {
    fun observarTodos(): Flow<List<Chamado>>
    fun observarTodosPorUsuario(usuarioEmail: String): Flow<List<Chamado>>
    fun observarPorId(id: Long): Flow<Chamado?>
    fun observarHistorico(chamadoId: Long): Flow<List<HistoricoChamado>>
    fun observarTodoHistorico(): Flow<List<HistoricoChamado>>
    suspend fun criar(chamado: Chamado, anexos: List<Uri>): Result<Chamado>
    suspend fun atualizarStatus(
        chamadoId: Long,
        novoStatus: StatusChamado,
        mensagem: String
    ): Result<Chamado>

    suspend fun salvarAvaliacao(chamadoId: Long, avaliacao: AvaliacaoChamado): Result<Unit>
    suspend fun sincronizarChamado(identificador: String): Result<Chamado>
    suspend fun avaliarChamado(id: String, nota: Int, comentario: String?): Result<Unit>
    fun listarChamadosAbertos(): Flow<List<Chamado>>
    suspend fun criarChamado(chamado: Chamado): Result<Chamado>
    suspend fun buscarPorId(id: Long): Chamado?
    suspend fun buscarHistorico(chamadoId: Long): List<HistoricoChamado>
    suspend fun sincronizarStatus(id: String): Result<Chamado>
    suspend fun buscarPorIdentificador(identificador: String): Chamado?

    /** Chamados resolvidos pela equipe e ainda aguardando teste/fechamento pelo usuário. */
    suspend fun contarAguardandoFechamento(): Int
    suspend fun buscarChamadosComSolucaoDisponivelNaoAlertados(versionCode: Int): List<Chamado>
    suspend fun marcarUpdateAlertado(chamadoIds: List<Long>)

    /**
     * Aplica uma resposta da equipe de suporte importada de um ZIP ao chamado local.
     * Atualiza status, resposta, sequenciaSync e registra entradas no histórico.
     *
     * Pré-condição: tokenSync e sequência já foram validados pelo use case chamador.
     */
    suspend fun aplicarResposta(chamadoId: Long, resposta: RespostaChamado): Result<Chamado>

    /**
     * Lista chamados corrigidos pela equipe técnica cuja versão de solução já está
     * disponível no app instalado, mas cujo resumo ainda não foi apresentado ao usuário.
     */
    suspend fun listarChamadosComSolucaoDisponivelNaoAlertados(versionCode: Int): List<Chamado>

    /**
     * Marca que o usuário já visualizou o resumo de correções integradas na versão instalada.
     */
    suspend fun marcarAlertaSolucaoExibido(chamadoIds: List<Long>)

}
