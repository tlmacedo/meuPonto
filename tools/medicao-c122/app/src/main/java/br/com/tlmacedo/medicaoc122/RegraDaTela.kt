package br.com.tlmacedo.medicaoc122

import android.content.Context
import android.os.Process
import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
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
 * P18 revista (spec, seção 8.6): `KEEP` em `Application.onCreate` e `UPDATE` no `ON_START` do `ProcessLifecycleOwner`, cada um na sua
 * corrotina. O observador é registrado antes do agendamento da partida, na ordem do `MeuPontoApplication`. O arquivo de controle `regra`,
 * gravado de fora (`p18_revista.py`, `p18_curta.py`), diz a política de cada origem; origem ausente não pede nada. Os eventos são gravados sempre.
 *
 * Medição curta (revisão 11): com `uma_vez`, só o primeiro `ON_START` do processo pede, e o pedido da tela sai `espera_ms` depois dele.
 * Sem os dois campos, é a regra da revisão 10: todo `ON_START`, sem espera.
 */
object RegraDaTela {

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // A escrita das linhas não divide corrotina com o pedido, para não atrasar o que se mede.
    private val escrita = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    private fun desdeInicioMs() = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()

    private fun evento(context: Context, nome: String, extra: Map<String, Any?> = emptyMap()) {
        val campos = mapOf("evento" to nome, "quando" to System.currentTimeMillis(), "desde_o_processo_ms" to desdeInicioMs()) + extra
        escrita.launch { Registro.gravar(context, "P18R-evento", campos) }
    }

    fun aoPartir(context: Context) {
        val regra = Controle.ler(context, "regra")?.let(::JSONObject) ?: return
        val umaVez = regra.optBoolean("uma_vez")
        var reparoPedido = false // só na memória do processo, só na thread principal
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                val quando = System.currentTimeMillis()
                if (!umaVez || !reparoPedido) {
                    reparoPedido = true
                    pedir(context, regra, "tela", regra.optLong("espera_ms"), quando)
                }
                evento(context, "ON_START")
            }

            override fun onStop(owner: LifecycleOwner) = evento(context, "ON_STOP")
        })
        evento(context, "partida", mapOf("regra" to regra))
        pedir(context, regra, "partida")
    }

    fun telaCriada(context: Context, comEstado: Boolean) = evento(context.applicationContext, "tela criada", mapOf("com_estado" to comEstado))

    fun telaParada(context: Context) = evento(context.applicationContext, "tela parada")

    private fun pedir(context: Context, regra: JSONObject, origem: String, esperaMs: Long = 0, onStart: Long? = null) {
        if (!regra.has(origem)) return
        val politica = regra.getString(origem)
        escopo.launch {
            if (esperaMs > 0) delay(esperaMs)
            val inicio = System.currentTimeMillis()
            val resultado = try {
                val pedido = PeriodicWorkRequestBuilder<TarefaReal>(15, TimeUnit.MINUTES).addTag("periodica")
                    .setBackoffCriteria(BackoffPolicy.LINEAR, regra.getLong("recuo_s"), TimeUnit.SECONDS).build()
                WorkManager.getInstance(context)
                    .enqueueUniquePeriodicWork("periodica", ExistingPeriodicWorkPolicy.valueOf(politica), pedido).await()
                "ok"
            } catch (e: Exception) {
                e.toString()
            }
            Registro.gravar(
                context, "P18R-pedido",
                mapOf("on_start" to onStart, "espera_ms" to esperaMs, "origem" to origem, "politica" to politica, "inicio" to inicio, "fim" to System.currentTimeMillis(), "resultado" to resultado),
            )
        }
    }
}
