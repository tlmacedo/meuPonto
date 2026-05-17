// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ads/PodeExibirAnunciosUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ads

import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Regra central para decidir se anúncios podem ser exibidos.
 *
 * Free:
 * - pode ver anúncios.
 *
 * Premium ativo:
 * - nunca vê anúncios, inclusive offline, pois a decisão usa o cache local
 *   observado pelo AssinaturaRepository.
 */
class PodeExibirAnunciosUseCase @Inject constructor(
    private val assinaturaRepository: AssinaturaRepository
) {
    operator fun invoke(): Flow<Boolean> {
        return assinaturaRepository.observarAssinatura()
            .map { assinatura -> !assinatura.isPremiumAtivo }
            .distinctUntilChanged()
    }
}
