package br.com.tlmacedo.meuponto.presentation.screen.assinatura

import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.EstadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura

data class AssinaturaUiState(
    val assinatura: AssinaturaUsuario? = null,
    val produtos: List<ProdutoAssinatura> = emptyList(),
    val estadoCompra: EstadoCompraAssinatura = EstadoCompraAssinatura.Idle
) {
    val isPremiumAtivo: Boolean
        get() = assinatura?.isPremiumAtivo == true
}

