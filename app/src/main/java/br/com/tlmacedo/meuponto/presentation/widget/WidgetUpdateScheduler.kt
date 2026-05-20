// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetUpdateScheduler.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Centraliza o agendamento do WidgetUpdateWorker.
 */
object WidgetUpdateScheduler {
    private const val MINUTE_WORK_NAME = "WidgetUpdateWorker.minute"

    fun scheduleNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WidgetUpdateWorker.WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleNextMinute(context: Context) {
        val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
            .setInitialDelay(1, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            MINUTE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
