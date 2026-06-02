package br.com.tlmacedo.meuponto.presentation.util

import android.content.Context
import android.content.Intent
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
