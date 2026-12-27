package br.com.tlmacedo.meuponto.presentation.bloqueio

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Como as telas avisam que o app vai sair para buscar um resultado (C-100). Quem fornece é a
 * `MainActivity`; fora dela (capturas, prévias) não há bloqueio e não faz nada.
 */
val LocalMarcarSaidaEsperandoResultado = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * Login da nuvem no navegador. A marca vem antes de abrir: o retorno chega por deep link, não por
 * resultado de Activity, então o `startActivityForResult` da `MainActivity` não o enxerga.
 */
fun abrirLoginDaNuvem(context: Context, url: String, marcarSaida: () -> Unit) {
    marcarSaida()
    CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
}
