package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import android.app.Activity
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ResultadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import javax.inject.Inject

class ComprarAssinaturaUseCase @Inject constructor(
    private val repository: AssinaturaRepository
) {
    suspend operator fun invoke(activity: Activity, produto: ProdutoAssinatura): ResultadoCompraAssinatura {
        return repository.comprar(activity, produto)
    }
}

