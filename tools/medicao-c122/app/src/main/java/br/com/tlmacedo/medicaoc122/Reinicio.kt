package br.com.tlmacedo.medicaoc122

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.system.ErrnoException
import android.system.Os
import java.io.RandomAccessFile
import java.nio.channels.FileLock

/** M5: encerra e reabre o app em sequência, registrando se o processo antigo ainda existia quando o novo nasceu. */
object Reinicio {

    // Presa pela vida do processo: se o novo conseguir pegá-la, o antigo já morreu.
    private var trava: FileLock? = null
    private var nascimento: Map<String, Any?>? = null

    fun iniciar(tela: Activity, forma: String, voltas: Int) {
        Controle.gravar(tela, "m5", "$forma;$voltas;$voltas;0;0")
        pegarTrava(tela)
        agendarSaida(tela)
    }

    /** Em `attachBaseContext`, o mais cedo possível. */
    fun aoNascer(base: Context) {
        val (forma, total, restantes, pidAntigo, saida) = (Controle.ler(base, "m5") ?: return).split(';')
        val antigoVivo = try {
            Os.kill(pidAntigo.toInt(), 0)
            true
        } catch (_: ErrnoException) {
            false
        }
        val livre = pegarTrava(base)
        nascimento = mapOf(
            "forma" to forma, "volta" to total.toInt() - restantes.toInt(), "de" to total.toInt(),
            "pid_antigo" to pidAntigo.toInt(), "pid_novo" to Process.myPid(), "antigo_ainda_vivo" to antigoVivo,
            "trava_livre" to livre, "saida_ate_nascer_ms" to Process.getStartElapsedRealtime() - saida.toLong(),
            "saida_ms" to saida.toLong(),
        )
    }

    fun aoAbrirTela(tela: Activity) {
        val dados = nascimento ?: return
        nascimento = null
        val campos = dados.toMutableMap()
        campos["saida_ate_tela_ms"] = SystemClock.elapsedRealtime() - campos.remove("saida_ms") as Long
        Registro.gravar(tela, "M5", campos)
        if (dados["volta"] == dados["de"]) {
            Controle.apagar(tela, "m5")
            Registro.gravar(tela, "FIM", mapOf("de" to "m5"))
        } else {
            agendarSaida(tela)
        }
    }

    private fun agendarSaida(tela: Activity) {
        Handler(Looper.getMainLooper()).postDelayed({ sair(tela) }, 1_200)
    }

    private fun sair(tela: Activity) {
        val (forma, total, restantes) = Controle.ler(tela, "m5")!!.split(';')
        val abrir = Intent.makeRestartActivityTask(android.content.ComponentName(tela, TelaMedicao::class.java))
        Controle.gravar(tela, "m5", "$forma;$total;${restantes.toInt() - 1};${Process.myPid()};${SystemClock.elapsedRealtime()}")
        try {
            when (forma) {
                "startActivity+exit", "startActivity+kill" -> tela.startActivity(abrir)
                "alarme+exit" -> tela.getSystemService(AlarmManager::class.java).set(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 300,
                    PendingIntent.getActivity(tela, 5, abrir, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT),
                )
            }
        } finally {
            if (forma != "startActivity+kill") Runtime.getRuntime().exit(0)
            Process.killProcess(Process.myPid())
        }
    }

    private fun pegarTrava(context: Context): Boolean {
        trava = RandomAccessFile(Controle.arquivo(context, "m5.trava"), "rw").channel.tryLock()
        return trava != null
    }
}
