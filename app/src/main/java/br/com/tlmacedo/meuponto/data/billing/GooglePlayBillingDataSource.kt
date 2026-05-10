package br.com.tlmacedo.meuponto.data.billing

import android.app.Activity
import android.content.Context
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaConstantes
import br.com.tlmacedo.meuponto.domain.model.assinatura.PeriodoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ResultadoCompraAssinatura
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * DataSource responsável por integrar com Google Play Billing.
 *
 * Boas práticas:
 * - manter um único BillingClient ativo;
 * - consultar compras ao conectar;
 * - reconhecer compras PURCHASED ainda não reconhecidas;
 * - não conceder assinatura para compras PENDING.
 */
@Singleton
class GooglePlayBillingDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) : PurchasesUpdatedListener {

    private val purchaseUpdates = MutableSharedFlow<List<Purchase>>(extraBufferCapacity = 1)

    private var productDetailsCache: List<ProductDetails> = emptyList()

    private val billingClient: BillingClient by lazy {
        BillingClient.newBuilder(context)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .build()
    }

    suspend fun conectar(): Boolean {
        if (billingClient.isReady) return true

        return suspendCancellableCoroutine { continuation ->
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    val ok = result.responseCode == BillingClient.BillingResponseCode.OK
                    if (!ok) {
                        Timber.w("Billing setup falhou: ${result.debugMessage}")
                    }
                    continuation.resume(ok)
                }

                override fun onBillingServiceDisconnected() {
                    Timber.w("Billing desconectado")
                }
            })
        }
    }

    suspend fun consultarProdutos(): List<ProdutoAssinatura> {
        if (!conectar()) return emptyList()

        val produtos = AssinaturaConstantes.TODOS_PRODUTOS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(produtos)
            .build()

        return suspendCancellableCoroutine { continuation ->
            billingClient.queryProductDetailsAsync(params) { result, response ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    Timber.w("Erro ao consultar produtos: ${result.debugMessage}")
                    continuation.resume(emptyList())
                    return@queryProductDetailsAsync
                }

                productDetailsCache = response.productDetailsList

                val mapped = response.productDetailsList.mapNotNull { it.toProdutoAssinatura() }
                continuation.resume(mapped)
            }
        }
    }

    suspend fun comprar(
        activity: Activity,
        produto: ProdutoAssinatura
    ): ResultadoCompraAssinatura {
        if (!conectar()) {
            Timber.w("Compra não iniciada: Billing indisponível.")
            return ResultadoCompraAssinatura.BillingIndisponivel
        }

        if (productDetailsCache.none { it.productId == produto.productId }) {
            consultarProdutos()
        }

        val details = productDetailsCache.firstOrNull { it.productId == produto.productId }
        if (details == null) {
            Timber.w("Compra não iniciada: produto não encontrado no cache: ${produto.productId}")
            return ResultadoCompraAssinatura.ProdutoIndisponivel
        }

        val offerToken = produto.tokenOferta
            ?: details.subscriptionOfferDetails
                ?.firstOrNull()
                ?.offerToken

        if (offerToken.isNullOrBlank()) {
            Timber.w("Compra não iniciada: produto sem offerToken: ${produto.productId}")
            return ResultadoCompraAssinatura.ProdutoIndisponivel
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        return result.toResultadoCompraAssinatura()
    }

    suspend fun restaurarCompras(): List<Purchase> {
        if (!conectar()) return emptyList()

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        return suspendCancellableCoroutine { continuation ->
            billingClient.queryPurchasesAsync(params) { result, purchases ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    Timber.w("Erro ao restaurar compras: ${result.debugMessage}")
                    continuation.resume(emptyList())
                    return@queryPurchasesAsync
                }

                continuation.resume(purchases)
            }
        }
    }

    suspend fun observarAtualizacoesCompra(): List<Purchase> {
        return purchaseUpdates.first()
    }

    suspend fun reconhecerCompraSeNecessario(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        if (purchase.isAcknowledged) return

        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        suspendCancellableCoroutine<Unit> { continuation ->
            billingClient.acknowledgePurchase(params) { result ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    Timber.w("Falha ao reconhecer compra: ${result.debugMessage}")
                }
                continuation.resume(Unit)
            }
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchaseUpdates.tryEmit(purchases.orEmpty())
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Timber.i("Usuário cancelou compra")
            }

            else -> {
                Timber.w("Erro no fluxo de compra: ${billingResult.debugMessage}")
            }
        }
    }


    private fun BillingResult.toResultadoCompraAssinatura(): ResultadoCompraAssinatura {
        return when (responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                ResultadoCompraAssinatura.Iniciada
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Timber.i("Usuário cancelou compra")
                ResultadoCompraAssinatura.Cancelada
            }

            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE -> {
                Timber.w("Compra não iniciada: serviço indisponível - $debugMessage")
                ResultadoCompraAssinatura.ServicoIndisponivel
            }

            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                Timber.w("Compra não iniciada: Billing indisponível - $debugMessage")
                ResultadoCompraAssinatura.BillingIndisponivel
            }

            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> {
                Timber.w("Compra não iniciada: item indisponível - $debugMessage")
                ResultadoCompraAssinatura.ProdutoIndisponivel
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                Timber.i("Compra não iniciada: item já comprado")
                ResultadoCompraAssinatura.ProdutoJaComprado
            }

            BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
            BillingClient.BillingResponseCode.SERVICE_TIMEOUT -> {
                Timber.w("Compra não iniciada: serviço desconectado/timeout - $debugMessage")
                ResultadoCompraAssinatura.ServicoIndisponivel
            }

            else -> {
                Timber.w("Compra não iniciada: $responseCode - $debugMessage")
                ResultadoCompraAssinatura.Erro(
                    codigo = responseCode,
                    detalhe = debugMessage
                )
            }
        }
    }

    private fun ProductDetails.toProdutoAssinatura(): ProdutoAssinatura? {
        val offer = subscriptionOfferDetails?.firstOrNull() ?: return null
        val phase = offer.pricingPhases.pricingPhaseList.firstOrNull() ?: return null

        val periodo = when (productId) {
            AssinaturaConstantes.PRODUCT_PREMIUM_YEARLY -> PeriodoAssinatura.ANUAL
            else -> PeriodoAssinatura.MENSAL
        }

        return ProdutoAssinatura(
            productId = productId,
            titulo = name,
            descricao = description,
            precoFormatado = phase.formattedPrice,
            periodo = periodo,
            tokenOferta = offer.offerToken,
            destaque = productId == AssinaturaConstantes.PRODUCT_PREMIUM_YEARLY
        )
    }
}

