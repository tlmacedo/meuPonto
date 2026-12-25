// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/LinhaDoTempoTextos.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import java.time.Duration
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R

/**
 * Textos das linhas de ligação da linha do tempo (entre uma batida e outra). Ficam fora do Compose
 * para serem testados na JVM: a tela só desenha o que estas funções decidem.
 */

/**
 * Intervalo entre a saída de um turno e a entrada do seguinte.
 *
 * @property titulo tipo da pausa ("Almoço", "Café", "Saída rápida"...)
 * @property real duração real, mostrada riscada; só vem preenchida quando a tolerância mudou o valor
 * @property considerado duração que entra no cálculo
 * @property comTolerancia true quando real e considerado diferem (a tela acrescenta "tolerância")
 */
internal data class TextoIntervalo(
    val titulo: String,
    val real: String?,
    val considerado: String,
    val comTolerancia: Boolean
)

/** Título do tipo de pausa, igual ao usado no resto do app. */
internal fun tituloDaPausa(res: Resources, tipo: TipoPausa): String = when (tipo) {
    TipoPausa.ALMOCO -> res.getString(R.string.comp_almoco)
    TipoPausa.CAFE -> res.getString(R.string.comp_cafe)
    TipoPausa.SAIDA_RAPIDA -> res.getString(R.string.comp_saida_rapida)
    TipoPausa.SAIDA_COM_RETORNO -> res.getString(R.string.comp_saida_com_retorno)
    TipoPausa.LANCHE -> res.getString(R.string.comp_lanche)
    TipoPausa.JANTAR -> res.getString(R.string.comp_jantar)
}

/**
 * Texto do intervalo que antecede o turno, ou null quando não houve pausa.
 * Regra: a tela não recalcula tolerância; usa o que o domínio já classificou
 * ([IntervaloPonto.temPausaConsideradaDiferenteDaReal]).
 */
internal fun textoDoIntervalo(res: Resources, intervalo: IntervaloPonto): TextoIntervalo? {
    if (!intervalo.temPausaAntes) return null
    val real = intervalo.formatarPausaAntesCompacta() ?: return null
    val considerado = intervalo.formatarPausaConsideradaCompacta() ?: real
    val ajustado = intervalo.temPausaConsideradaDiferenteDaReal && considerado != real
    return TextoIntervalo(
        titulo = tituloDaPausa(res, intervalo.tipoPausa ?: TipoPausa.ALMOCO),
        real = if (ajustado) real else null,
        considerado = considerado,
        comTolerancia = ajustado
    )
}

/** Turno fechado: "04h 03min trabalhados". */
internal fun textoTurnoFechado(res: Resources, duracaoCompacta: String): String = res.getString(R.string.comp_trabalhados, duracaoCompacta)

/** Turno aberto: "03:24:11 em andamento" (cronômetro com segundos). */
internal fun textoTurnoEmAndamento(res: Resources, duracao: Duration): String =
    res.getString(R.string.comp_em_andamento, formatarDuracaoTimelineHHMMSS(duracao))

/** Intervalo aberto: "00:12:05 em intervalo". */
internal fun textoIntervaloEmAndamento(res: Resources, duracao: Duration): String =
    res.getString(R.string.comp_em_intervalo, formatarDuracaoTimelineHHMMSS(duracao))

/**
 * "Almoço · 01h 12min → 01h 00min · tolerância": o valor real riscado só aparece quando a tolerância o
 * mudou. Usado igual na linha do tempo e nos blocos.
 */
internal fun textoAnotadoDoIntervalo(res: Resources, texto: TextoIntervalo): AnnotatedString = buildAnnotatedString {
    append(texto.titulo)
    append(" · ")
    if (texto.real != null) {
        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(texto.real) }
        append(" → ")
    }
    append(texto.considerado)
    if (texto.comTolerancia) append(res.getString(R.string.comp_tolerancia))
}
