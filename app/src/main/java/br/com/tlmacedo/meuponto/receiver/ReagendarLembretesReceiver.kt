package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * O grafo do Hilt só pode ser montado depois de conferir o portão, e `@AndroidEntryPoint` o montaria antes de qualquer
 * código nosso (C-122, spec §8.3).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReagendarLembretesEntryPoint {
    fun agendarLembretesUseCase(): AgendarLembretesUseCase
}

class ReagendarLembretesReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Com a restauração parada não há dados para reagendar; a partida que abrir o portão reagenda.
        if (!PortaoDaPartida.aberto) return
        val action = intent.action ?: return
        if (action !in ACOES_REAGENDAR) return

        val agendarLembretesUseCase = EntryPointAccessors
            .fromApplication(context.applicationContext, ReagendarLembretesEntryPoint::class.java)
            .agendarLembretesUseCase()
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
