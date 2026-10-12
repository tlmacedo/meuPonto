package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.SincronizadorCatalogoMensagens
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Atualiza o catálogo remoto de mensagens de notificação uma vez por dia, só com rede.
 * Falhas nunca fazem o trabalho falhar: a próxima execução periódica tenta de novo.
 */
@HiltWorker
class SincronizarMensagensWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParameters: WorkerParameters,
    private val sincronizador: SincronizadorCatalogoMensagens
) : CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result = executar(sincronizador)

    companion object {
        const val WORK_NAME = "sincronizar_mensagens_notificacao"

        /** Separado do `doWork` para ser testável sem o WorkManager. */
        suspend fun executar(sincronizador: SincronizadorCatalogoMensagens): ListenableWorker.Result {
            sincronizador.sincronizar(forcar = true)
            return ListenableWorker.Result.success()
        }
    }
}
