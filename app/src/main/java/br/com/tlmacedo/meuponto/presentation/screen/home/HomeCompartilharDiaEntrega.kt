// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeCompartilharDiaEntrega.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.presentation.util.criarIntentCompartilhamentoDia
import br.com.tlmacedo.meuponto.util.findActivity
import timber.log.Timber

/**
 * Com 2+ fotos o envio usa ACTION_SEND_MULTIPLE e alguns apps (WhatsApp) descartam o texto.
 * Por segurança o texto também vai para a área de transferência nesse caso; se o aparelho
 * confirmar que o texto chega junto, basta desligar aqui (validação no aparelho do CHM-20261110-DED31C20).
 */
internal const val COPIAR_TEXTO_COM_VARIAS_FOTOS = true

/**
 * Abre o seletor do Android com o texto do dia (e as fotos). Devolve uma mensagem curta para
 * o aviso da tela, ou null quando não há nada a avisar.
 */
internal fun entregarCompartilhamentoDia(context: Context, evento: HomeUiEvent.CompartilharDia): String? {
    val copiou = COPIAR_TEXTO_COM_VARIAS_FOTOS && evento.fotos.size >= 2 && runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Ponto do dia", evento.texto))
    }.isSuccess
    return try {
        val intent = criarIntentCompartilhamentoDia(context, evento.texto, evento.fotos)
        val chooser = Intent.createChooser(intent, "Compartilhar o dia")
        val origem = context.findActivity() ?: context.also { chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        origem.startActivity(chooser)
        Timber.i("evento=home_compartilhar_dia_chooser fotos=${evento.fotos.size} textoCopiado=$copiou")
        if (copiou) "Texto copiado. Se o app não trouxer o texto, cole na conversa." else null
    } catch (e: ActivityNotFoundException) {
        Timber.e(e, "evento=home_compartilhar_dia_sem_app")
        "Nenhum aplicativo disponível para compartilhar."
    } catch (e: Exception) {
        Timber.e(e, "evento=home_compartilhar_dia_chooser_falha")
        "Não foi possível abrir o compartilhamento."
    }
}
