package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.datastore.AssinaturaTestOverrideDataSource
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

class AssinaturaTestOverrideReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!BuildConfig.ASSINATURA_TEST_OVERRIDE_ENABLED) {
            Timber.w("Override de assinatura ignorado: build sem suporte de teste.")
            return
        }

        if (intent.action != ACTION_DEBUG_ASSINATURA) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val plano = intent.getStringExtra(EXTRA_PLANO)?.trim()?.uppercase()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val dataSource = AssinaturaTestOverrideDataSource(appContext)
                when (plano) {
                    PlanoAssinatura.FREE.name -> dataSource.salvarPlanoOverride(PlanoAssinatura.FREE)
                    PlanoAssinatura.PREMIUM.name -> dataSource.salvarPlanoOverride(PlanoAssinatura.PREMIUM)
                    PlanoAssinatura.PRO.name -> dataSource.salvarPlanoOverride(PlanoAssinatura.PRO)
                    PLANO_REAL -> dataSource.limpar()
                    else -> Timber.w("Plano de override inválido: %s", plano)
                }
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
