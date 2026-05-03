package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import javax.inject.Inject

class ObservarProdutosAssinaturaUseCase @Inject constructor(
    private val repository: AssinaturaRepository
) {
    operator fun invoke() = repository.observarProdutos()
}

