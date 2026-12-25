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
import br.com.tlmacedo.meuponto.R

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
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.home_ponto_do_dia), evento.texto))
    }.isSuccess
    return try {
        val intent = criarIntentCompartilhamentoDia(context, evento.texto, evento.fotos)
        val chooser = Intent.createChooser(intent, context.getString(R.string.home_compartilhar_o_dia))
        val origem = context.findActivity() ?: context.also { chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        origem.startActivity(chooser)
        Timber.i("evento=home_compartilhar_dia_chooser fotos=${evento.fotos.size} textoCopiado=$copiou")
        if (copiou) context.getString(R.string.home_texto_copiado_se_o_app_nao) else null
    } catch (e: ActivityNotFoundException) {
        Timber.e(e, "evento=home_compartilhar_dia_sem_app")
        context.getString(R.string.home_nenhum_aplicativo_disponivel_para_compartilhar)
    } catch (e: Exception) {
        Timber.e(e, "evento=home_compartilhar_dia_chooser_falha")
        context.getString(R.string.home_nao_foi_possivel_abrir_o_compartilhamento)
    }
}
