// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/LinhaDoTempoTextos.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import java.time.Duration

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
internal fun tituloDaPausa(tipo: TipoPausa): String = when (tipo) {
    TipoPausa.ALMOCO -> "Almoço"
    TipoPausa.CAFE -> "Café"
    TipoPausa.SAIDA_RAPIDA -> "Saída rápida"
    TipoPausa.SAIDA_COM_RETORNO -> "Saída com retorno"
    TipoPausa.LANCHE -> "Lanche"
    TipoPausa.JANTAR -> "Jantar"
}

/**
 * Texto do intervalo que antecede o turno, ou null quando não houve pausa.
 * Regra: a tela não recalcula tolerância; usa o que o domínio já classificou
 * ([IntervaloPonto.temPausaConsideradaDiferenteDaReal]).
 */
internal fun textoDoIntervalo(intervalo: IntervaloPonto): TextoIntervalo? {
    if (!intervalo.temPausaAntes) return null
    val real = intervalo.formatarPausaAntesCompacta() ?: return null
    val considerado = intervalo.formatarPausaConsideradaCompacta() ?: real
    val ajustado = intervalo.temPausaConsideradaDiferenteDaReal && considerado != real
    return TextoIntervalo(
        titulo = tituloDaPausa(intervalo.tipoPausa ?: TipoPausa.ALMOCO),
        real = if (ajustado) real else null,
        considerado = considerado,
        comTolerancia = ajustado
    )
}

/** Turno fechado: "04h 03min trabalhados". */
internal fun textoTurnoFechado(duracaoCompacta: String): String = "$duracaoCompacta trabalhados"

/** Turno aberto: "03:24:11 em andamento" (cronômetro com segundos). */
internal fun textoTurnoEmAndamento(duracao: Duration): String =
    "${formatarDuracaoTimelineHHMMSS(duracao)} em andamento"

/** Intervalo aberto: "00:12:05 em intervalo". */
internal fun textoIntervaloEmAndamento(duracao: Duration): String =
    "${formatarDuracaoTimelineHHMMSS(duracao)} em intervalo"
