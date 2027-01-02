// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/receiver/ChamadoSyncResetReceiver.kt
package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoSyncOutboxDao
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler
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
interface ChamadoSyncResetEntryPoint {
    fun chamadoDao(): ChamadoDao
    fun outboxDao(): ChamadoSyncOutboxDao
    fun syncPreferences(): ChamadoSyncPreferences
    fun syncScheduler(): ChamadoSyncScheduler
}

/**
 * Ferramenta de teste (somente builds debug, registrado no AndroidManifest de
 * debug): zera o estado de sincronização de chamados SEM apagar os dados do
 * app, para re-testar o sync completo contra um backend recém-zerado.
 *
 * - Desfaz o vínculo remoto de todos os chamados (remoteId/codigoPublico/syncStatus).
 * - Limpa a outbox, o cursor, a flag de bootstrap e os tokens JWT do device.
 * - Dispara um ciclo de sync imediato: o app re-registra o dispositivo e
 *   reenvia todos os chamados pelo bootstrap (dedupe por codigo_local no backend).
 *
 * Uso:
 *   adb shell am broadcast -a br.com.tlmacedo.meuponto.DEBUG_RESET_SYNC_CHAMADOS \
 *     -p br.com.tlmacedo.meuponto.debug
 */
class ChamadoSyncResetReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!PortaoDaPartida.aberto) return
        if (!BuildConfig.DEBUG) {
            Timber.w("Reset de sync de chamados ignorado: build não é debug.")
            return
        }

        if (intent.action != ACTION_DEBUG_RESET_SYNC) return

        val dependencias = EntryPointAccessors
            .fromApplication(context.applicationContext, ChamadoSyncResetEntryPoint::class.java)
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                dependencias.chamadoDao().resetarVinculosRemotos()
                dependencias.outboxDao().limparTodos()
                dependencias.syncPreferences().resetarEstadoSync()
                dependencias.syncScheduler().agendarSyncImediato()
                Timber.i("ChamadoSyncResetReceiver: estado de sync zerado; novo bootstrap agendado.")
            }.onFailure { erro ->
                Timber.e(erro, "Falha ao resetar estado de sync de chamados.")
            }
            pendingResult.finish()
        }
    }

    companion object {
        const val ACTION_DEBUG_RESET_SYNC = "br.com.tlmacedo.meuponto.DEBUG_RESET_SYNC_CHAMADOS"
    }
}
