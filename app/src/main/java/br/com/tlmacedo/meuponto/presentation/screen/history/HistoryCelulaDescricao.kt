// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCelulaDescricao.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Abreviações de palavras longas do nome do feriado (coube mal nos ~38dp úteis da célula do telefone). */
private val ABREVIACOES_FERIADO = listOf(
    "Nossa Senhora" to "Nsra",
    "Nossa Sra." to "Nsra",
    "Santo" to "S.",
    "Santa" to "Sta.",
    "Independência" to "Indep.",
    "República" to "Rep.",
    "Aparecida" to "Aparec.",
    "Proclamação" to "Procl.",
    "Consciência" to "Consc.",
    "Confraternização" to "Confrat.",
    "Universal" to "Univ."
)

private val CONECTIVOS = setOf("de", "da", "do", "dos", "das", "e")

/** Primeira letra maiúscula em cada palavra, exceto conectivos ("Consciência negra" fica "Consc. Negra"). */
private fun capitalizarPalavras(texto: String): String = texto.split(' ').joinToString(" ") { palavra ->
    if (palavra.lowercase() in CONECTIVOS) palavra.lowercase() else palavra.replaceFirstChar { it.uppercaseChar() }
}

private val PREFIXO_DIA_DE = Regex("^dia\\s+(d[aeo]s?)\\s+", RegexOption.IGNORE_CASE)

/**
 * Nome curto do feriado para a célula: tira "Dia de/da/do", abrevia termos comuns ("Nossa Senhora" vira "Nsra")
 * e nunca devolve vazio (cai no nome original e, em último caso, em "Feriado").
 */
fun nomeCurtoDoFeriado(res: Resources, nome: String?): String {
    val original = nome?.trim().orEmpty()
    if (original.isEmpty()) return res.getString(R.string.historico_feriado)
    var curto = PREFIXO_DIA_DE.replace(original, "")
    ABREVIACOES_FERIADO.forEach { (longo, abrev) ->
        curto = curto.replace(Regex("\\b${Regex.escape(longo)}(?=\\s|$)", RegexOption.IGNORE_CASE), abrev)
    }
    curto = curto.replace(Regex("\\s+"), " ").trim()
    return capitalizarPalavras(curto).ifEmpty { original }
}

/** Posição (atual, total) do dia no período, em dias corridos; `null` fora do período. */
private fun posicaoNoPeriodo(data: LocalDate, inicio: LocalDate, fim: LocalDate): Pair<Int, Int>? {
    if (data.isBefore(inicio) || data.isAfter(fim)) return null
    val total = ChronoUnit.DAYS.between(inicio, fim).toInt() + 1
    val atual = ChronoUnit.DAYS.between(inicio, data).toInt() + 1
    return atual to total
}

/**
 * Descrição das férias na célula: dia atual do período sobre o total, em dias corridos ("3/20 dias",
 * "1/1 dia"). `null` quando [data] não está no período.
 */
fun descricaoDiasDeFerias(res: Resources, data: LocalDate, inicio: LocalDate, fim: LocalDate): String? =
    posicaoNoPeriodo(data, inicio, fim)?.let { (atual, total) ->
        res.getQuantityString(R.plurals.historico_dia_do_periodo, formaPlural(total), atual, total)
    }

/** Frase do leitor de tela para as férias ("dia 3 de 20 de férias"); `null` fora do período. */
fun falaDiasDeFerias(res: Resources, data: LocalDate, inicio: LocalDate, fim: LocalDate): String? =
    posicaoNoPeriodo(data, inicio, fim)?.let { (atual, total) ->
        res.getString(R.string.historico_fala_dia_de_ferias, atual, total)
    }
