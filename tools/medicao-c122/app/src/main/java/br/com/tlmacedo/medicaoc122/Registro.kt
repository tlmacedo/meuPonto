package br.com.tlmacedo.medicaoc122

import android.content.Context
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.system.ErrnoException
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.util.Collections

const val TAG = "MEDICAO"

/** Uma linha JSON por resultado, em `files/medicao/resultado.jsonl` e no logcat. */
object Registro {

    @Synchronized
    fun gravar(context: Context, medicao: String, campos: Map<String, Any?>) {
        val linha = JSONObject()
            .put("medicao", medicao)
            .put("api", Build.VERSION.SDK_INT)
            .put("pid", Process.myPid())
            .put("hora", System.currentTimeMillis())
        campos.forEach { (chave, valor) -> linha.put(chave, JSONObject.wrap(valor) ?: JSONObject.NULL) }
        Log.i(TAG, linha.toString())
        // S7-S8: com este sinal o próprio instrumento não escreve em disco; as linhas ficam só no logcat.
        if (File(context.noBackupFilesDir, "medicao/mudo").exists()) return
        arquivo(context).apply { parentFile!!.mkdirs() }.appendText("$linha\n")
    }

    fun arquivo(context: Context) = File(context.filesDir, "medicao/resultado.jsonl")
}

/** Eventos da partida, na ordem em que aconteceram neste processo (M6). */
object LinhaDoTempo {

    private val eventos = Collections.synchronizedList(mutableListOf<String>())

    fun marcar(evento: String) {
        val desdeInicioMs = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
        eventos += "${eventos.size + 1}. +${desdeInicioMs}ms $evento"
        Log.i(TAG, "partida pid=${Process.myPid()} +${desdeInicioMs}ms $evento")
    }

    fun lista(): List<String> = synchronized(eventos) { eventos.toList() }
}

/** Resultado de uma operação de disco: "ok" ou a exceção, com o errno quando houver. */
fun tentar(acao: () -> Any?): String = try {
    val retorno = acao()
    if (retorno == false) "FALSE" else "ok"
} catch (e: ErrnoException) {
    "ErrnoException ${android.system.OsConstants.errnoName(e.errno)}"
} catch (e: Exception) {
    "${e.javaClass.simpleName}: ${e.message}"
}
