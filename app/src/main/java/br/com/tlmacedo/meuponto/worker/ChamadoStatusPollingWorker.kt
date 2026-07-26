// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/worker/ChamadoStatusPollingWorker.kt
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
 * Retry periódico em segundo plano (8h via ChamadoSyncScheduler) somente
 * enquanto houver operações locais na outbox. Executa o mesmo ciclo do
 * ChamadoSyncWorker, incluindo a
 * reconferência completa dos chamados não fechados; o cursor incremental
 * garante que rodadas repetidas sejam baratas e idempotentes.
 */
@HiltWorker
class ChamadoStatusPollingWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val chamadoSyncRepository: ChamadoSyncRepository,
    private val sistemaNotificacaoService: SistemaNotificacaoService,
    private val chamadoSyncScheduler: ChamadoSyncScheduler,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Timber.i("evento=chamado_status_polling_worker_inicio func=doWork")
        if (!chamadoSyncRepository.habilitado) return Result.success()

        return try {
            // Reconferência completa: busca mudanças de cada chamado não fechado no
            // backend (status mais atual da equipe, completude, anexos pendentes).
            chamadoSyncRepository.executarResyncCompletoSeNecessario()
                .onFailure { Timber.w(it, "Reconferência falhou durante polling") }

            chamadoSyncRepository.executarBootstrapSeNecessario()
                .onFailure { Timber.w(it, "Bootstrap falhou durante polling") }

            // Correções já instaladas viram OP_VERSAO antes do upload — o status
            // avança para "aguardando validação" sem o usuário abrir o app.
            runCatching { chamadoSyncRepository.enfileirarConfirmacoesDeVersaoInstalada() }
                .onFailure { Timber.w(it, "Falha ao detectar versão instalada no polling") }

            chamadoSyncRepository.processarOutbox()
                .onFailure { Timber.w(it, "Upload da outbox falhou durante polling") }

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

            if (download.isSuccess) Result.success() else Result.retry()
        } catch (e: Exception) {
            Timber.e(
                e,
                "evento=chamado_status_polling_worker_falha_critica tentativa=%d motivo=%s",
                runAttemptCount,
                e.message
            )
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "ChamadoStatusPollingWorker"
    }
}
