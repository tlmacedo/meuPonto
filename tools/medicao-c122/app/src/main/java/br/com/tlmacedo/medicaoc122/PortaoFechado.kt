package br.com.tlmacedo.medicaoc122

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobScheduler
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.hilt.work.HiltWorker
import androidx.hilt.work.HiltWorkerFactory
import androidx.room.Room
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.await
import androidx.work.impl.WorkManagerImpl
import dagger.Module
import dagger.Provides
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.InstallIn
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.concurrent.thread

/** Dependência injetada: prova se o Hilt montou o grafo. */
@Singleton
class ServicoInjetado @Inject constructor() {
    init { LinhaDoTempo.marcar("Hilt criou ServicoInjetado") }
    fun responder() = "injetado"
}

/** Room montado pelo Hilt e nunca aberto, como o do Meu Ponto nas telas injetadas com o portão fechado (S8). */
@Module
@InstallIn(SingletonComponent::class)
object ModuloBanco {
    @Provides
    @Singleton
    fun banco(@ApplicationContext context: Context): BancoV2 {
        LinhaDoTempo.marcar("Hilt montou o Room, sem abrir")
        return Room.databaseBuilder(context, BancoV2::class.java, "s8.db").build()
    }
}

// ---- M9 ----

/** Fábrica da spec (8.2): escolhe ao criar cada tarefa e nunca lê o campo injetado cedo. */
class FabricaConformePortao(private val hilt: () -> HiltWorkerFactory?) : WorkerFactory() {
    override fun createWorker(ctx: Context, classe: String, parametros: WorkerParameters): ListenableWorker? {
        val real = hilt()
        LinhaDoTempo.marcar("fábrica pede $classe (portão ${Portao.motivoFechado ?: "aberto"}, hilt=${real != null})")
        return if (Portao.aberto && real != null) real.createWorker(ctx, classe, parametros) else TarefaParada(ctx, parametros)
    }
}

class TarefaParada(ctx: Context, parametros: WorkerParameters) : CoroutineWorker(ctx, parametros) {
    override suspend fun doWork(): Result {
        registrarTarefa(applicationContext, "retry", this)
        return Result.retry()
    }
}

@HiltWorker
class TarefaReal @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted parametros: WorkerParameters,
    private val servico: ServicoInjetado,
) : CoroutineWorker(ctx, parametros) {
    @SuppressLint("RestrictedApi")
    private val geracao = parametros.generation

    override suspend fun doWork(): Result {
        // P18: a hora do início é gravada à parte, para comparar com a do UPDATE da mesma partida.
        Registro.gravar(
            applicationContext, "M9-inicio",
            mapOf("tarefa" to tags.filterNot { '.' in it }, "tentativa" to runAttemptCount, "geracao" to geracao),
        )
        Controle.ler(applicationContext, "duracao_ms")?.let { delay(it.trim().toLong()) }
        if (runAttemptCount == 0 && Controle.ler(applicationContext, "repete_na_primeira") != null) {
            registrarTarefa(applicationContext, "retry da primeira tentativa", this)
            return Result.retry()
        }
        // Grupo de controle: a tarefa real também pede nova tentativa, com o portão aberto.
        if (Controle.ler(applicationContext, "real_repete") != null) {
            registrarTarefa(applicationContext, "retry da tarefa real", this)
            return Result.retry()
        }
        registrarTarefa(applicationContext, "success (${servico.responder()})", this)
        return Result.success()
    }
}

private fun registrarTarefa(context: Context, resposta: String, tarefa: ListenableWorker) = Registro.gravar(
    context, "M9",
    mapOf(
        "resposta" to resposta, "tarefa" to tarefa.tags.filterNot { '.' in it }, "tentativa" to tarefa.runAttemptCount,
        "portao" to (Portao.motivoFechado ?: "aberto"), "partida" to LinhaDoTempo.lista(),
    ),
)

object Agenda {

    fun agendar(context: Context, esperaS: Long, recuoS: Long, recuoPeriodicaS: Long): Unit = runBlocking {
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniqueWork(
            "avulsa", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<TarefaReal>().addTag("avulsa")
                .setInitialDelay(esperaS, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.LINEAR, recuoS, TimeUnit.SECONDS).build(),
        ).await()
        wm.enqueueUniquePeriodicWork(
            "periodica", ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            PeriodicWorkRequestBuilder<TarefaReal>(15, TimeUnit.MINUTES).addTag("periodica")
                .setInitialDelay(esperaS, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.LINEAR, recuoPeriodicaS, TimeUnit.SECONDS).build(),
        ).await()
    }

    /**
     * Tira o trabalho do sistema de todas as tarefas. O padrão chama o mesmo `Scheduler.cancel` que o WorkManager usa: cancela o
     * trabalho e apaga a linha de `SystemIdInfo`, sem mexer na tarefa. Com `manterNumero`, só o JobScheduler é esvaziado.
     */
    @SuppressLint("RestrictedApi")
    fun perderTrabalhos(context: Context, manterNumero: Boolean) {
        val wm = WorkManagerImpl.getInstance(context)
        val ids = mutableListOf<String>()
        wm.workDatabase.openHelper.readableDatabase.query("SELECT work_spec_id FROM SystemIdInfo").use { while (it.moveToNext()) ids += it.getString(0) }
        if (manterNumero) {
            val sistema = context.getSystemService(JobScheduler::class.java)
            (if (Build.VERSION.SDK_INT >= 34) sistema.forNamespace("androidx.work.systemjobscheduler") else sistema).cancelAll()
        } else {
            wm.schedulers.filter { it.hasLimitedSchedulingSlots() }.forEach { agendador -> ids.forEach(agendador::cancel) }
        }
        Registro.gravar(context, "M9-perder", mapOf("tarefas_com_trabalho_antes" to ids, "manter_numero" to manterNumero))
    }

    /** Apaga as tarefas terminadas. O número de trabalho que sobra numa delas faz a partida seguinte achar que há o que reagendar. */
    fun podar(context: Context): Unit = runBlocking { WorkManager.getInstance(context).pruneWork().await() }

    /** Equivalente ao `scheduleNow` da spec (7.6): uma tarefa única, sem espera, com REPLACE. */
    fun enfileirarNova(context: Context): Unit = runBlocking {
        WorkManager.getInstance(context)
            .enqueueUniqueWork("nova", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<TarefaReal>().addTag("nova").build()).await()
        Registro.gravar(context, "M9-nova", mapOf("portao" to (Portao.motivoFechado ?: "aberto")))
    }

    fun soIniciar(context: Context) {
        WorkManager.getInstance(context)
        Registro.gravar(context, "M9-so-iniciar", mapOf("portao" to (Portao.motivoFechado ?: "aberto")))
    }

    fun gravarEstado(context: Context): Unit = runBlocking {
        val wm = WorkManager.getInstance(context)
        for (nome in listOf("avulsa", "periodica")) wm.getWorkInfosForUniqueWorkFlow(nome).first().forEach {
            Registro.gravar(
                context, "M9-estado",
                mapOf("tarefa" to nome, "estado" to it.state.name, "tentativas" to it.runAttemptCount, "portao" to (Portao.motivoFechado ?: "aberto")),
            )
        }
    }

    fun cancelar(context: Context): Unit = runBlocking { WorkManager.getInstance(context).cancelAllWork().await() }

    fun fecharPortao(context: Context, estado: String) {
        Portao.raiz(context).deleteRecursively()
        File(Portao.raiz(context), estado).mkdirs()
    }

    fun abrirPortao(context: Context) { Portao.raiz(context).deleteRecursively() }

    fun agendarAlarme(context: Context) = context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
        AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 8_000,
        PendingIntent.getBroadcast(
            context, 12, Intent(context, ReceptorAlarme::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT,
        ),
    )
}

// ---- M12 ----

object Aviso {

    /** Só `NotificationManager` e PendingIntent; `origem` diz de onde na partida a chamada saiu. */
    fun notificar(context: Context, id: Int, origem: String) {
        val gerente = context.getSystemService(NotificationManager::class.java)
        val resultado = tentar {
            gerente.createNotificationChannel(
                NotificationChannel("restauracao", "Restauração", NotificationManager.IMPORTANCE_DEFAULT),
            )
            gerente.notify(
                id,
                Notification.Builder(context, "restauracao")
                    .setSmallIcon(android.R.drawable.stat_notify_error)
                    .setContentTitle("Restauração parada ($origem)")
                    .setContentText("Toque para abrir a tela de parada")
                    .setOnlyAlertOnce(true)
                    .setContentIntent(
                        PendingIntent.getActivity(
                            context, id, Intent(context, TelaParada::class.java).putExtra("origem", origem),
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                        ),
                    )
                    .build(),
            )
        }
        Registro.gravar(
            context, "M12",
            mapOf(
                "origem" to origem, "resultado" to resultado, "permitido" to gerente.areNotificationsEnabled(),
                "applicationContext_nulo" to (context.applicationContext == null), "portao" to (Portao.motivoFechado ?: "aberto"),
            ),
        )
    }
}

class ReceptorAlarme : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        LinhaDoTempo.marcar("ReceptorAlarme.onReceive")
        Registro.gravar(
            context, "M12-alarme",
            mapOf("portao" to (Portao.motivoFechado ?: "aberto"), "partida" to LinhaDoTempo.lista()),
        )
    }
}

/** Tela de parada: sem Hilt. */
class TelaParada : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { textSize = 24f; setPadding(48, 400, 48, 48); text = "Restauração parada: ${Portao.motivoFechado}" })
        Registro.gravar(
            this, "M12-toque",
            mapOf("origem" to intent.getStringExtra("origem"), "portao" to (Portao.motivoFechado ?: "aberto")),
        )
    }
}

/** S8: tela com injeção do Hilt num processo cuja `Application.super.onCreate()` não rodou. */
@AndroidEntryPoint
class TelaComHilt : ComponentActivity() {

    @Inject lateinit var servico: ServicoInjetado
    @Inject lateinit var banco: BancoV2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Registro.gravar(
            this, "S7-S8",
            mapOf("portao" to (Portao.motivoFechado ?: "aberto"), "servico" to servico.responder(), "partida" to LinhaDoTempo.lista()),
        )
        // Controle positivo: prova que a listagem percebe um banco aberto.
        if (intent.getBooleanExtra("abrir_banco", false)) thread { Registro.gravar(this, "S8-controle", mapOf("linhas" to banco.dao().contar())) }
        Registro.gravar(this, "FIM", mapOf("de" to "hilt"))
    }
}
