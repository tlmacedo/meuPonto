package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.datastore.AssinaturaTestOverrideDataSource
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * O grafo do Hilt só pode ser montado depois de conferir o portão, e `@AndroidEntryPoint` o montaria antes de qualquer
 * código nosso (C-122, spec §8.3).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AssinaturaTestOverrideEntryPoint {
    fun testOverrideDataSource(): AssinaturaTestOverrideDataSource
}

class AssinaturaTestOverrideReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!PortaoDaPartida.aberto) return
        if (!BuildConfig.ASSINATURA_TEST_OVERRIDE_ENABLED) {
            Timber.w("Override de assinatura ignorado: build sem suporte de teste.")
            return
        }

        if (intent.action != ACTION_DEBUG_ASSINATURA) return

        val testOverrideDataSource = EntryPointAccessors
            .fromApplication(context.applicationContext, AssinaturaTestOverrideEntryPoint::class.java)
            .testOverrideDataSource()
        val pendingResult = goAsync()
        val plano = intent.getStringExtra(EXTRA_PLANO)?.trim()?.uppercase()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                when (plano) {
                    PlanoAssinatura.FREE.name -> testOverrideDataSource.salvarPlanoOverride(
                        PlanoAssinatura.FREE
                    )

                    PlanoAssinatura.PREMIUM.name -> testOverrideDataSource.salvarPlanoOverride(
                        PlanoAssinatura.PREMIUM
                    )

                    PlanoAssinatura.PRO.name -> testOverrideDataSource.salvarPlanoOverride(
                        PlanoAssinatura.PRO
                    )

                    PLANO_REAL -> testOverrideDataSource.limpar()
                    else -> Timber.w("Plano de override inválido: %s", plano)
                }
                Timber.i("AssinaturaTestOverrideReceiver: Override aplicado: %s", plano)
            }.onFailure { erro ->
                Timber.e(erro, "Falha ao aplicar override de assinatura.")
            }
            pendingResult.finish()
        }
    }

    companion object {
        const val ACTION_DEBUG_ASSINATURA = "br.com.tlmacedo.meuponto.DEBUG_ASSINATURA"
        const val EXTRA_PLANO = "plano"
        private const val PLANO_REAL = "REAL"
    }
}
