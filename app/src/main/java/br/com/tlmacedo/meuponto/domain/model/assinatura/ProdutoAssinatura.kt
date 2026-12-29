package br.com.tlmacedo.meuponto.domain.model.assinatura

/**
 * Produto de assinatura exibido no paywall.
 *
 * Este modelo isola a UI da API da Google Play Billing.
 */
data class ProdutoAssinatura(
    val productId: String,
    val titulo: String,
    val descricao: String,
    val precoFormatado: String,
    val periodo: PeriodoAssinatura,
    val tokenOferta: String? = null,
    val destaque: Boolean = false
)

/** Período de cobrança. O rótulo não fica aqui (C-88): a tela usa `rotuloRes()`. */
enum class PeriodoAssinatura {
    MENSAL,
    ANUAL
}

