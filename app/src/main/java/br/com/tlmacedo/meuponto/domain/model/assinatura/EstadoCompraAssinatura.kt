package br.com.tlmacedo.meuponto.domain.model.assinatura

/**
 * Estado simplificado do fluxo de compra.
 */
sealed interface EstadoCompraAssinatura {
    data object Idle : EstadoCompraAssinatura
    data object Carregando : EstadoCompraAssinatura
    data object Comprando : EstadoCompraAssinatura
    data object Restaurando : EstadoCompraAssinatura
    data object CompraConcluida : EstadoCompraAssinatura
    data class Erro(val mensagem: String) : EstadoCompraAssinatura
}

