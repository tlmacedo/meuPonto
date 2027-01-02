// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetUpdateScheduler.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Centraliza o agendamento do WidgetUpdateWorker.
 */
object WidgetUpdateScheduler {
    private const val MINUTE_WORK_NAME = "WidgetUpdateWorker.minute"

    /** Devolve o pedido, para quem precisa saber se ele foi gravado. */
    fun scheduleNow(context: Context): Operation {
        val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()

        return WorkManager.getInstance(context).enqueueUniqueWork(
            WidgetUpdateWorker.WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    /**
     * Reagenda para a próxima virada de minuto do relógio (segundo 0), em vez
     * de "daqui a 60s" a partir de agora — evita que a cadeia de reagendamento
     * derive e desalinhe do relógio real do telefone (CHM widget minuto a minuto).
     */
    fun scheduleNextMinute(context: Context) {
        val agora = LocalTime.now()
        val delayMillis = (60 - agora.second) * 1000L - agora.nano / 1_000_000L

        val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            MINUTE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
