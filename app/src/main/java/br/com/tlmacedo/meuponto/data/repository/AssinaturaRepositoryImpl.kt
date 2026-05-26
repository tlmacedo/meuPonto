// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AssinaturaRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import android.app.Activity
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.billing.GooglePlayBillingDataSource
import br.com.tlmacedo.meuponto.data.local.datastore.AssinaturaLocalDataSource
import br.com.tlmacedo.meuponto.data.local.datastore.AssinaturaTestOverrideDataSource
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaConstantes
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaTestOverrideResolver
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.OrigemAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ResultadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import com.android.billingclient.api.Purchase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementação da assinatura usando Google Play Billing + cache local.
 */
@Singleton
class AssinaturaRepositoryImpl @Inject constructor(
    private val localDataSource: AssinaturaLocalDataSource,
    private val testOverrideDataSource: AssinaturaTestOverrideDataSource,
    private val billingDataSource: GooglePlayBillingDataSource
) : AssinaturaRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val produtos = MutableStateFlow<List<ProdutoAssinatura>>(emptyList())

    init {
        observarComprasEmBackground()
    }

    override fun observarAssinatura(): Flow<AssinaturaUsuario> {
        if (!BuildConfig.ASSINATURA_TEST_OVERRIDE_ENABLED) {
            return localDataSource.observar()
        }

        return combine(
            localDataSource.observar(),
            testOverrideDataSource.observarPlanoOverride()
        ) { assinaturaReal, planoOverride ->
            AssinaturaTestOverrideResolver.resolver(
                assinaturaReal = assinaturaReal,
                planoOverride = planoOverride,
                overrideHabilitado = BuildConfig.ASSINATURA_TEST_OVERRIDE_ENABLED
            )
        }
    }

    override fun observarProdutos(): Flow<List<ProdutoAssinatura>> {
        return produtos
    }

    override suspend fun conectar() {
        billingDataSource.conectar()
        restaurarCompras()
    }

    override suspend fun carregarProdutos() {
        produtos.value = billingDataSource.consultarProdutos()
    }

    override suspend fun comprar(activity: Activity, produto: ProdutoAssinatura): ResultadoCompraAssinatura {
        return billingDataSource.comprar(activity, produto)
    }

    override suspend fun restaurarCompras() {
        val compras = billingDataSource.restaurarCompras()
        processarCompras(compras)
    }

    private fun observarComprasEmBackground() {
        scope.launch {
            while (true) {
                val compras = billingDataSource.observarAtualizacoesCompra()
                processarCompras(compras)
            }
        }
    }

    private suspend fun processarCompras(compras: List<Purchase>) {
        val compraAtiva = compras.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PURCHASED &&
                    it.products.any { productId ->
                        productId in AssinaturaConstantes.TODOS_PRODUTOS
                    }
        }

        if (compraAtiva == null) {
            localDataSource.limpar()
            return
        }

        billingDataSource.reconhecerCompraSeNecessario(compraAtiva)

        val productId = compraAtiva.products.firstOrNull {
            it in AssinaturaConstantes.TODOS_PRODUTOS
        }

        val assinatura = AssinaturaUsuario(
            usuarioId = "local_user",
            plano = PlanoAssinatura.PREMIUM,
            origem = OrigemAssinatura.GOOGLE_PLAY
        )

        Timber.i("Assinatura premium ativa via Google Play: $productId")
        localDataSource.salvar(assinatura)
    }
}
