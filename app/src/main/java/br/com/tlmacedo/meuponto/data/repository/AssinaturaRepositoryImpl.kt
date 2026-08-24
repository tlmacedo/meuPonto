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
import br.com.tlmacedo.meuponto.domain.model.assinatura.PremiumPromocionalResolver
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AssinaturaRepositoryImpl @Inject constructor(
    private val localDataSource: AssinaturaLocalDataSource,
    private val billingDataSource: GooglePlayBillingDataSource,
    private val testOverrideDataSource: AssinaturaTestOverrideDataSource
) : AssinaturaRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val produtos = MutableStateFlow<List<ProdutoAssinatura>>(emptyList())
    private var assinaturaSemOverride: AssinaturaUsuario? = null
    private val testOverride = MutableStateFlow<String?>(null)

    init {
        observarComprasEmBackground()
        if (BuildConfig.ASSINATURA_TEST_OVERRIDE_ENABLED) {
            sincronizarTestOverride()
            observarTestOverrideEmBackground()
        }
    }

    override fun observarAssinatura(): Flow<AssinaturaUsuario> {
        val comPremiumPromocional = localDataSource.observar().map { assinaturaReal ->
            PremiumPromocionalResolver.resolver(assinaturaReal, BuildConfig.VERSION_NAME)
        }

        if (!BuildConfig.ASSINATURA_TEST_OVERRIDE_ENABLED) {
            return comPremiumPromocional
        }

        return combine(
            comPremiumPromocional,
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
            assinaturaSemOverride = null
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
        assinaturaSemOverride = assinatura

        val assinaturaFinal = if (BuildConfig.ASSINATURA_TEST_OVERRIDE_ENABLED) {
            AssinaturaTestOverrideResolver.combinar(assinatura, testOverride.value)
        } else {
            assinatura
        }

        localDataSource.salvar(assinaturaFinal)
    }

    private fun sincronizarTestOverride() {
        scope.launch {
            Timber.d("AssinaturaRepositoryImpl: Iniciando sincronização do test override")
            try {
                testOverrideDataSource.observarOverride().collect { overrideString ->
                    Timber.d("AssinaturaRepositoryImpl: Test override coletado: $overrideString")
                    testOverride.value = overrideString
                }
            } catch (e: Exception) {
                Timber.e(e, "AssinaturaRepositoryImpl: Erro ao sincronizar test override")
            }
        }
    }

    private fun observarTestOverrideEmBackground() {
        scope.launch {
            Timber.d("AssinaturaRepositoryImpl: Iniciando observação de mudanças no test override")
            try {
                testOverride.collect { overrideString ->
                    Timber.d("AssinaturaRepositoryImpl: Test override coletado (observação): $overrideString, assinaturaSemOverride=$assinaturaSemOverride")

                    val assinaturaReal = assinaturaSemOverride ?: run {
                        Timber.d("AssinaturaRepositoryImpl: Assinatura real ainda não disponível, ignorando")
                        return@collect
                    }

                    val assinaturaFinal = AssinaturaTestOverrideResolver.combinar(assinaturaReal, overrideString)
                    Timber.i("AssinaturaRepositoryImpl: Salvando assinatura com override aplicado: $assinaturaFinal")
                    localDataSource.salvar(assinaturaFinal)
                }
            } catch (e: Exception) {
                Timber.e(e, "AssinaturaRepositoryImpl: Erro ao observar test override")
            }
        }
    }
}
