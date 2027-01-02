package br.com.tlmacedo.meuponto.presentation.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Process
import android.util.Log
import br.com.tlmacedo.meuponto.data.local.restauracao.TAG_DA_PARTIDA
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.presentation.MainActivity
import br.com.tlmacedo.meuponto.presentation.restauracao.RestauracaoParadaActivity
import timber.log.Timber

/**
 * Reinicia o app após restauração completa de backup.
 *
 * Necessário porque a restauração substitui o banco SQLite e o app usa
 * Room/Hilt/ViewModels como singletons dentro do processo atual.
 */
fun Context.reiniciarAplicativoAposRestauracao() {
    val launchIntent = packageManager.getLaunchIntentForPackage(packageName)

    if (launchIntent == null || launchIntent.component == null) {
        Timber.w("Não foi possível localizar launchIntent para reiniciar o app.")
        return
    }

    val restartIntent = Intent.makeRestartActivityTask(launchIntent.component)
    startActivity(restartIntent)

    Runtime.getRuntime().exit(0)
}

/**
 * Reabre o app num processo novo, que aplica a restauração local pendente (C-122, spec §9). Ao contrário da função acima,
 * encerra SEMPRE: o app vivo continuaria gravando num estado que será substituído. Se não reabrir sozinho, a aplicação
 * acontece quando a pessoa o abrir. Sem Timber: roda também com o portão fechado.
 *
 * @param depoisDeTentar a pessoa tocou em "Tentar de novo" (P26)
 * @param encerrar trocado nos testes
 */
internal fun Context.reiniciarParaAplicar(depoisDeTentar: Boolean = false, encerrar: () -> Unit = ::encerrarProcesso) {
    try {
        startActivity(
            Intent.makeRestartActivityTask(ComponentName(this, MainActivity::class.java)).apply {
                if (depoisDeTentar) putExtra(RestauracaoParadaActivity.EXTRA_DEPOIS_DE_TENTAR, true)
            }
        )
    } catch (e: Exception) {
        Log.w(TAG_DA_PARTIDA, textoTecnico("o app não reabriu sozinho"), e)
    } finally {
        encerrar()
    }
}

/** `exit` pode voltar se algo o recusar; aí o sistema derruba o processo. */
internal fun encerrarProcesso() {
    try {
        Runtime.getRuntime().exit(0)
    } finally {
        Process.killProcess(Process.myPid())
    }
}
