// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/worker/ChamadoSyncScheduler.kt
package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Agendamento do ciclo de sync de chamados (padrão do CloudImageSyncScheduler):
 * - OneTime imediato ao abrir/retornar ao app ou acessar chamados.
 * - Periódico de 8h apenas enquanto houver operação local na outbox.
 * - Mudanças feitas pelo suporte são consultadas na próxima abertura do app,
 *   sem polling de status enquanto ele estiver fechado.
 */
@Singleton
class ChamadoSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val chamadoSyncRepository: ChamadoSyncRepository,
) {
    companion object {
        private const val PERIODIC_WORK_NAME = "ChamadoSyncPeriodico"
        private const val INTERVALO_PERIODICO_HORAS = 8L
    }

    private val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Dispara um ciclo de sync imediato (upload + download). */
    fun agendarSyncImediato() {
        if (!chamadoSyncRepository.habilitado) return

        val request = OneTimeWorkRequestBuilder<ChamadoSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(ChamadoSyncWorker.WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }

    /** Mantém retry periódico apenas para operações locais ainda não enviadas. */
    suspend fun ajustarAgendamentoPeriodico() {
        if (!chamadoSyncRepository.habilitado) return

        val precisaRetryOutbox = chamadoSyncRepository.existePendencia()

        val workManager = WorkManager.getInstance(context)

        if (precisaRetryOutbox) {
            val request = PeriodicWorkRequestBuilder<ChamadoStatusPollingWorker>(
                INTERVALO_PERIODICO_HORAS, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            // UPDATE também substitui instalações antigas que mantinham polling
            // apenas por existirem chamados ativos.
            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            Timber.d("Sem outbox pendente: sync periódico de chamados cancelado")
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }
}
