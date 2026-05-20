package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class LembreteHoraIntervaloWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val preferenciasRepository: PreferenciasRepository,
    private val lembreteService: LembreteNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val config = preferenciasRepository.obterConfiguracaoNotificacoes()
            if (!preferenciasRepository.isNotificacoesHabilitadas() || !config.horaIntervaloAtivo) {
                return Result.success()
            }
            lembreteService.notificarHoraIntervalo()
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Erro no LembreteHoraIntervaloWorker")
            Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "lembrete_hora_intervalo"
    }
}
