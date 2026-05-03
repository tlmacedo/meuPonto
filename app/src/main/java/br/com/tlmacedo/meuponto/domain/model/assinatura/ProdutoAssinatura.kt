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

enum class PeriodoAssinatura(
    val label: String
) {
    MENSAL("Mensal"),
    ANUAL("Anual")
}

