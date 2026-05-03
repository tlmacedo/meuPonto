package br.com.tlmacedo.meuponto.domain.model.assinatura

/**
 * IDs dos produtos cadastrados na Google Play Console.
 *
 * Atenção:
 * estes IDs precisam existir exatamente iguais na Play Console.
 */
object AssinaturaConstantes {
    const val PRODUCT_PREMIUM_MONTHLY = "meuponto_premium_monthly"
    const val PRODUCT_PREMIUM_YEARLY = "meuponto_premium_yearly"

    val TODOS_PRODUTOS = listOf(
        PRODUCT_PREMIUM_MONTHLY,
        PRODUCT_PREMIUM_YEARLY
    )
}

