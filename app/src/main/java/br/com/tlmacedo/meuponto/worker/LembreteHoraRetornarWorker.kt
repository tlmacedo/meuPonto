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
class LembreteHoraRetornarWorker @AssistedInject constructor(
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
            if (!preferenciasRepository.isNotificacoesHabilitadas() || !config.horaRetornarAtivo) {
                return Result.success()
            }

            val empregoId = preferenciasRepository.obterEmpregoAtivoId()
                ?: empregoRepository.buscarAtivos().firstOrNull()?.id
                ?: return Result.success()

            val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, LocalDate.now())

            // Guarda: só notifica se há exatamente 2 pontos (saída almoço registrada, volta ainda não).
            if (pontos.size != 2) return Result.success()

            lembreteService.notificarHoraRetornar()
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Erro no LembreteHoraRetornarWorker")
            Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "lembrete_hora_retornar"
    }
}
