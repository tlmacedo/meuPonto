// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/worker/ChamadoSyncScheduler.kt
package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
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
 * - Periódico de 8h enquanto houver operação local na outbox OU chamado não
 *   fechado — mudanças de status feitas pelo suporte precisam chegar ao
 *   aparelho mesmo com o app fechado.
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
        enfileirarImediato(ExistingWorkPolicy.KEEP)
    }

    /**
     * Troca o envio imediato que já está na fila, que pode ter perdido o trabalho no agendador do sistema (P18, C-122). Só
     * para a partida que encontrou uma restauração: no uso normal, o `REPLACE` cortaria um envio em andamento.
     *
     * @return o pedido, ou nulo se o sync está desabilitado e nada foi trocado
     */
    fun trocarSyncImediato(): Operation? = enfileirarImediato(ExistingWorkPolicy.REPLACE)

    private fun enfileirarImediato(politica: ExistingWorkPolicy): Operation? {
        if (!chamadoSyncRepository.habilitado) return null

        val request = OneTimeWorkRequestBuilder<ChamadoSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        return WorkManager.getInstance(context)
            .enqueueUniqueWork(ChamadoSyncWorker.WORK_NAME, politica, request)
    }

    /**
     * Mantém o ciclo periódico enquanto houver algo a enviar (outbox) ou a
     * acompanhar (chamado não fechado, cujo status pode mudar no suporte).
     */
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

            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            Timber.d("Sem outbox pendente nem chamado ativo: sync periódico cancelado")
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }
}
