package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.data.local.datastore.AssinaturaTestOverrideDataSource
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class AssinaturaTestOverrideReceiver : BroadcastReceiver() {

    @Inject
    lateinit var dataSource: AssinaturaTestOverrideDataSource

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "br.com.tlmacedo.meuponto.DEBUG_ASSINATURA") {
            return
        }

        val plano = intent.getStringExtra("plano") ?: return

        if (!isPlanoValido(plano)) {
            Timber.w("Plano inválido para override: $plano")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            dataSource.salvarOverride(plano)
            Timber.i("Override de assinatura alterado para: $plano")
        }
    }

    private fun isPlanoValido(plano: String): Boolean {
        return try {
            PlanoAssinatura.valueOf(plano)
            true
        } catch (e: IllegalArgumentException) {
            plano == "REAL"
        }
    }
}
