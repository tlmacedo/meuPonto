package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReagendarLembretesReceiver : BroadcastReceiver() {

    @Inject
    lateinit var agendarLembretesUseCase: AgendarLembretesUseCase

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ACOES_REAGENDAR) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                agendarLembretesUseCase()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val ACOES_REAGENDAR = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED
        )
    }
}
