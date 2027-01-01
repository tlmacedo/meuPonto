package br.com.tlmacedo.medicaoc122

import android.annotation.SuppressLint
import android.content.Context
import android.os.Process
import android.os.SystemClock
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * P18: a partida reenfileira as mesmas tarefas, numa corrotina em segundo plano disparada no `Application.onCreate`, como no Meu Ponto.
 * O pedido é um JSON gravado de fora (`p18.py`), com o processo morto, para não gastar uma partida só com a preparação.
 */
object Reparo {

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun desdeInicioMs() = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()

    fun aoPartir(context: Context) {
        val pedido = Controle.ler(context, "p18")?.let(::JSONObject) ?: return
        if (pedido.optBoolean("uso_unico")) Controle.apagar(context, "p18")
        escopo.launch {
            delay(pedido.optLong("atraso_ms"))
            val tarefas = pedido.getJSONArray("tarefas")
            for (i in 0 until tarefas.length()) {
                val t = tarefas.getJSONObject(i)
                val inicio = System.currentTimeMillis()
                val inicioMs = desdeInicioMs()
                val resultado = try { enfileirar(context, t); "ok" } catch (e: Exception) { e.toString() }
                Registro.gravar(
                    context, "P18-reenfileirou",
                    mapOf(
                        "tarefa" to t.getString("nome"), "politica" to t.getString("politica"), "resultado" to resultado, "inicio" to inicio,
                        "desde_o_processo_ms" to listOf(inicioMs, desdeInicioMs()), "ultima" to (i == tarefas.length() - 1),
                    ),
                )
            }
        }
        // Partida lenta: a corrotina termina antes de o sistema entregar o trabalho ao processo. Cobre a ordem "UPDATE antes da tarefa".
        SystemClock.sleep(pedido.optLong("segurar_oncreate_ms"))
    }

    @SuppressLint("RestrictedApi")
    private suspend fun enfileirar(context: Context, t: JSONObject) {
        val wm = WorkManager.getInstance(context)
        val nome = t.getString("nome")
        val recuo = t.optLong("recuo_s", 30)
        val espera = t.optLong("espera_s")
        if (t.has("periodo_s")) {
            val pedido = PeriodicWorkRequestBuilder<TarefaReal>(15, TimeUnit.MINUTES).addTag(nome)
                .setInitialDelay(espera, TimeUnit.SECONDS).setBackoffCriteria(BackoffPolicy.LINEAR, recuo, TimeUnit.SECONDS).build()
            // Período encurtado, abaixo do mínimo de 15 min do construtor: só o valor muda, o caminho no WorkManager é o mesmo.
            val periodoMs = t.getLong("periodo_s") * 1000
            if (periodoMs < pedido.workSpec.intervalDuration) {
                pedido.workSpec.intervalDuration = periodoMs
                pedido.workSpec.flexDuration = periodoMs
            }
            wm.enqueueUniquePeriodicWork(nome, ExistingPeriodicWorkPolicy.valueOf(t.getString("politica")), pedido).await()
        } else {
            val pedido = OneTimeWorkRequestBuilder<TarefaReal>().addTag(nome)
                .setInitialDelay(espera, TimeUnit.SECONDS).setBackoffCriteria(BackoffPolicy.LINEAR, recuo, TimeUnit.SECONDS).build()
            wm.enqueueUniqueWork(nome, ExistingWorkPolicy.valueOf(t.getString("politica")), pedido).await()
        }
    }
}
