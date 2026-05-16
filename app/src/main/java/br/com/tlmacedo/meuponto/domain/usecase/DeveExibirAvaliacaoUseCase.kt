package br.com.tlmacedo.meuponto.domain.usecase

import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import javax.inject.Inject

private const val MINIMO_PONTOS_PARA_PEDIR_AVALIACAO = 10

/**
 * Decide se deve exibir o diálogo de avaliação da Play Store.
 *
 * Retorna true apenas quando:
 * - o usuário registrou pelo menos [MINIMO_PONTOS_PARA_PEDIR_AVALIACAO] pontos
 * - E o pedido ainda não foi feito antes
 *
 * Ao retornar true, também marca internamente que o pedido foi solicitado,
 * evitando repetição.
 */
class DeveExibirAvaliacaoUseCase @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository
) {
    suspend operator fun invoke(): Boolean {
        val total = preferenciasRepository.incrementarTotalPontosRegistrados()
        if (total < MINIMO_PONTOS_PARA_PEDIR_AVALIACAO) return false
        if (preferenciasRepository.isAvaliacaoJaSolicitada()) return false
        preferenciasRepository.marcarAvaliacaoSolicitada()
        return true
    }
}
