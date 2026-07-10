// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/worker/ChamadoSyncWorker.kt
package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

/**
 * Ciclo completo de sincronização de chamados (orquestrador):
 * 1. Bootstrap dos legados (uma única vez).
 * 2. Upload da outbox (criações, reaberturas, validações pendentes).
 * 3. Download incremental de eventos (status, respostas) via cursor.
 * 4. Reajusta o agendamento periódico conforme o estado resultante.
 */
@HiltWorker
class ChamadoSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val chamadoSyncRepository: ChamadoSyncRepository,
    private val sistemaNotificacaoService: SistemaNotificacaoService,
    private val chamadoSyncScheduler: ChamadoSyncScheduler,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!chamadoSyncRepository.habilitado) {
            Timber.d("ChamadoSyncWorker: sync desabilitado (sem CHAMADO_API_BASE_URL)")
            return Result.success()
        }

        return try {
            chamadoSyncRepository.executarResyncCompletoSeNecessario()
                .onFailure {
                    Timber.w(
                        it,
                        "Resync completo one-time falhou; seguirá tentando nos próximos ciclos"
                    )
                }

            chamadoSyncRepository.executarBootstrapSeNecessario()
                .onFailure {
                    Timber.w(
                        it,
                        "Bootstrap falhou; seguirá tentando nos próximos ciclos"
                    )
                }

            val upload = chamadoSyncRepository.processarOutbox()
            val download = chamadoSyncRepository.sincronizarEventos()

            download.getOrNull()?.forEach { evento ->
                if (evento.statusAnterior != null && evento.statusNovo != null &&
                    evento.statusAnterior != evento.statusNovo
                ) {
                    sistemaNotificacaoService.notificarMudancaStatusChamado(
                        identificador = evento.identificador,
                        statusAnterior = evento.statusAnterior,
                        statusNovo = evento.statusNovo,
                    )
                }
            }

            chamadoSyncScheduler.ajustarAgendamentoPeriodico()

            when {
                upload.isSuccess && download.isSuccess -> Result.success()
                runAttemptCount < 3 -> Result.retry()
                else -> Result.failure()
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro crítico no ChamadoSyncWorker")
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "ChamadoSyncImediato"
    }
}
