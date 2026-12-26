// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/worker/AgendadorTarefasApp.kt
package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Agendamentos permanentes do app. Usado na partida do processo e ao fim da exclusão de conta,
 * que cancela tudo e segue para o onboarding sem reiniciar o processo.
 *
 * Cada passo é isolado: uma falha vai para o log e não impede os demais.
 */
@Singleton
class AgendadorTarefasApp @Inject constructor(
    @ApplicationContext private val context: Context,
    private val agendarLembretesUseCase: AgendarLembretesUseCase,
    private val chamadoSyncScheduler: ChamadoSyncScheduler,
    private val backupScheduler: BackupScheduler,
    private val cloudImageSyncScheduler: CloudImageSyncScheduler
) {

    /**
     * @param dadosPreservados `false` depois que o banco foi apagado: um backup enviaria o banco
     * vazio e o sync de chamados registraria o aparelho de novo, podendo trazer dados de volta.
     */
    suspend fun agendar(dadosPreservados: Boolean = true) {
        // Primeiro os periódicos: não podem esperar as etapas suspensas abaixo.
        agendarPeriodicos()

        passo("lixeira") { TrashCleanupWorker.schedule(context) }
        // Sem emprego, só cancela alarmes e registra "indisponível".
        passo("lembretes") { agendarLembretesUseCase() }

        if (dadosPreservados) {
            passo("chamados.imediato") { chamadoSyncScheduler.agendarSyncImediato() }
            // Retry periódico só permanece quando há operação local na outbox.
            passo("chamados.periodico") { chamadoSyncScheduler.ajustarAgendamentoPeriodico() }
            /*
             * Reconcilia o WorkManager com as flags de backup automático (local/nuvem) do
             * DataStore: restaurar um backup ou reinstalar recria as preferências, mas não o
             * agendamento, que mora no banco interno do WorkManager.
             */
            passo("backup") { backupScheduler.reagendarTodosAtivos() }
            // A fila de envio de fotos não é periódica: quem cancelou tudo precisa recolocá-la.
            passo("fotos.fila") { cloudImageSyncScheduler.enqueueIfAutomaticBackupEnabled() }
        }
    }

    private fun agendarPeriodicos() {
        // Toleram o app sem dados.
        periodicoIsolado("widgets") {
            periodico(
                "widget_update_periodic",
                PeriodicWorkRequestBuilder<WidgetUpdateWorker>(15, TimeUnit.MINUTES)
            )
        }
        periodicoIsolado("alerta_jornada") {
            periodico(
                AlertaJornadaESaldoWorker.WORK_NAME,
                PeriodicWorkRequestBuilder<AlertaJornadaESaldoWorker>(15, TimeUnit.MINUTES)
            )
        }
        periodicoIsolado("atualizacao_app") {
            periodico(
                CheckAppUpdateWorker.WORK_NAME,
                PeriodicWorkRequestBuilder<CheckAppUpdateWorker>(12, TimeUnit.HOURS)
                    .setConstraints(comRede())
            )
        }
        periodicoIsolado("mensagens") {
            periodico(
                SincronizarMensagensWorker.WORK_NAME,
                PeriodicWorkRequestBuilder<SincronizarMensagensWorker>(24, TimeUnit.HOURS)
                    .setConstraints(comRede())
            )
        }
    }

    private fun comRede() =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private fun periodico(nome: String, pedido: androidx.work.PeriodicWorkRequest.Builder) {
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(nome, ExistingPeriodicWorkPolicy.KEEP, pedido.build())
    }

    private fun periodicoIsolado(nome: String, bloco: () -> Unit) {
        try {
            bloco()
        } catch (e: Exception) {
            Timber.e(e, "Agendamento de tarefas: falha em %s", nome)
        }
    }

    private suspend fun passo(nome: String, bloco: suspend () -> Unit) {
        try {
            bloco()
        } catch (e: Exception) {
            // Repassa só o cancelamento de quem chamou.
            currentCoroutineContext().ensureActive()
            Timber.e(e, "Agendamento de tarefas: falha em %s", nome)
        }
    }
}
