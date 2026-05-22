package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.time.LocalDate

@HiltWorker
class LembreteHoraIrCasaWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val preferenciasRepository: PreferenciasRepository,
    private val pontoRepository: PontoRepository,
    private val empregoRepository: EmpregoRepository,
    private val lembreteService: LembreteNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val config = preferenciasRepository.obterConfiguracaoNotificacoes()
            if (!preferenciasRepository.isNotificacoesHabilitadas() || !config.horaIrCasaAtivo) {
                return Result.success()
            }

            val empregoId = preferenciasRepository.obterEmpregoAtivoId()
                ?: empregoRepository.buscarAtivos().firstOrNull()?.id
                ?: return Result.success()

            val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, LocalDate.now())

            // Guarda: só notifica se houver uma saída pendente (quantidade ímpar de pontos > 0).
            // pontos.isEmpty()      → nenhuma entrada registrada ainda, não faz sentido notificar saída.
            // pontos.size % 2 == 0 → último evento já foi uma saída (ou dia não iniciado).
            if (pontos.isEmpty() || pontos.size % 2 == 0) return Result.success()

            val atrasado = inputData.getBoolean(KEY_ATRASADO, false)
            lembreteService.notificarHoraIrParaCasa(atrasado = atrasado)
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Erro no LembreteHoraIrCasaWorker")
            Result.failure()
        }
    }

    companion object {
        const val WORK_NAME_ANTES = "lembrete_hora_ir_casa_antes"
        const val WORK_NAME_DEPOIS = "lembrete_hora_ir_casa_depois"
        const val KEY_ATRASADO = "atrasado"
    }
}
