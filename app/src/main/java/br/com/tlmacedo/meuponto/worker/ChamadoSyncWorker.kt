// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/worker/ChamadoSyncWorker.kt
package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.io.IOException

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
        Timber.i("evento=chamado_sync_worker_inicio func=doWork")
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

            // Correções já instaladas viram OP_VERSAO antes do upload — o status
            // avança para "aguardando validação" sem o usuário abrir o app.
            runCatching { chamadoSyncRepository.enfileirarConfirmacoesDeVersaoInstalada() }
                .onFailure { Timber.w(it, "Falha ao detectar versão instalada") }

            val uploadInicial = chamadoSyncRepository.processarOutbox()

            // A confirmação precisa acontecer depois de criação e anexos. O
            // ciclo anterior reconferia antes do upload e deixava o usuário
            // preso em "confirmando recebimento" até o polling de 8 horas.
            val confirmacaoPosUpload: kotlin.Result<Int> = if (uploadInicial.isSuccess) {
                chamadoSyncRepository.executarResyncCompletoSeNecessario()
            } else {
                kotlin.Result.failure(
                    uploadInicial.exceptionOrNull() ?: IOException(textoTecnico("Upload falhou"))
                )
            }

            // Se a reconferência detectou divergência e recolocou operações na
            // outbox, tenta corrigi-las no mesmo ciclo e confirma novamente.
            val reparo: kotlin.Result<Int> = if (confirmacaoPosUpload.isSuccess) {
                chamadoSyncRepository.processarOutbox()
            } else {
                kotlin.Result.success(0)
            }
            val confirmacaoFinal = if (reparo.getOrNull() != null && reparo.getOrNull()!! > 0) {
                chamadoSyncRepository.executarResyncCompletoSeNecessario()
            } else {
                confirmacaoPosUpload
            }
            val download = chamadoSyncRepository.sincronizarEventos()

            // Eventos aplicados podem ter trazido a versão de correção (análise
            // ou resposta): confirma no MESMO ciclo, sem esperar o próximo.
            if (download.getOrNull().orEmpty().isNotEmpty()) {
                runCatching {
                    if (chamadoSyncRepository.enfileirarConfirmacoesDeVersaoInstalada() > 0) {
                        chamadoSyncRepository.processarOutbox()
                    }
                }.onFailure { Timber.w(it, "Falha ao confirmar versão pós-download") }
            }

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
                uploadInicial.isSuccess && reparo.isSuccess &&
                        confirmacaoFinal.isSuccess && download.isSuccess -> Result.success()
                // Falhas de rede não podem transformar uma pendência offline em
                // estado terminal. O backoff do WorkManager continua tentando
                // até que o telefone volte a alcançar o Backend.
                else -> Result.retry()
            }
        } catch (e: Exception) {
            Timber.e(
                e,
                "evento=chamado_sync_worker_falha_critica tentativa=%d motivo=%s",
                runAttemptCount,
                e.message
            )
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "ChamadoSyncImediato"
    }
}
