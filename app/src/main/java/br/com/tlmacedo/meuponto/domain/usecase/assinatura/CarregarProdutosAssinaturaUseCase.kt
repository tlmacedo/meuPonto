package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import javax.inject.Inject

class CarregarProdutosAssinaturaUseCase @Inject constructor(
    private val repository: AssinaturaRepository
) {
    suspend operator fun invoke() {
        repository.conectar()
        repository.carregarProdutos()
    }
}

