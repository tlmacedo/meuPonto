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
 * Login da nuvem no navegador. O retorno chega por deep link, não por resultado de Activity, então o
 * `startActivityForResult` da `MainActivity` não o enxerga e a marca é feita aqui. Ela vem só depois de
 * a abertura ser aceita: se não houver navegador e a chamada falhar, não sobra marca para dispensar o
 * bloqueio numa saída de verdade (o app só para depois, então a marca ainda chega a tempo).
 */
fun abrirLoginDaNuvem(context: Context, url: String, marcarSaida: () -> Unit) {
    CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
    marcarSaida()
}
