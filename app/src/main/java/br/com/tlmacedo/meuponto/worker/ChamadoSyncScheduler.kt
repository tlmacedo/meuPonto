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
 * - OneTime imediato ao criar chamado ou abrir a tela de chamados.
 * - Periódico de 8h (~3x/dia, em segundo plano mesmo com o app fechado)
 *   somente enquanto houver chamado não fechado ou outbox pendente.
 * - Cancela o periódico quando tudo está fechado — sem polling à toa.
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

    /** Liga ou desliga o polling periódico conforme o estado atual. */
    suspend fun ajustarAgendamentoPeriodico() {
        if (!chamadoSyncRepository.habilitado) return

        val precisaPolling = chamadoSyncRepository.existePendencia() ||
                chamadoSyncRepository.contarChamadosAtivos() > 0

        val workManager = WorkManager.getInstance(context)

        if (precisaPolling) {
            val request = PeriodicWorkRequestBuilder<ChamadoStatusPollingWorker>(
                INTERVALO_PERIODICO_HORAS, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            // UPDATE (não KEEP): garante que instalações antigas com o intervalo
            // de 15 min migrem para o novo intervalo de 8h.
            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            Timber.d("Sem chamados ativos nem outbox pendente: polling periódico cancelado")
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }
}
