package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Textos puros do descanso das férias no detalhe do ciclo (testáveis sem Compose). */
object TextosDescansoCiclo {
    const val INDISPONIVEL = "Descanso indisponível no momento."

    private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
    private val DATA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)
    private val DIA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd", PT_BR)
    private val DATA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM", PT_BR)

    /** "08/07 a 24/07/2026"; se virar o ano, o ano aparece nas duas datas. */
    fun periodo(inicio: LocalDate, fim: LocalDate): String =
        if (inicio.year == fim.year) "${inicio.format(DATA_CURTA)} a ${fim.format(DATA_COMPLETA)}"
        else "${inicio.format(DATA_COMPLETA)} a ${fim.format(DATA_COMPLETA)}"

    /** "08/07 a 24/07/2026 · 17 de férias · ganho 6 · descanso 23" (+ " · previsto" para férias futuras). */
    fun linhaFerias(d: DescansoFerias): String =
        "${periodo(d.inicio, d.fim)} · ${d.diasFerias} de férias · ganho ${d.ganho} · descanso ${d.total}" +
            if (d.previsto) " · previsto" else ""

    fun antesDepois(d: DescansoFerias): String = "antes ${d.antes} · depois ${d.depois}"

    fun resumoCiclo(c: DescansoDoCiclo): String = "Descanso no ciclo: ganho ${c.ganho} · total ${c.total}"

    /** Resumo da linha para leitor de tela: as cores da faixa não são a única fonte da informação. */
    fun descricaoLinha(d: DescansoFerias): String {
        val previstas = if (d.previsto) ", previstas" else ""
        return "Férias de ${periodo(d.inicio, d.fim)}$previstas. ${dias(d.diasFerias)} de férias, " +
            "ganho de ${dias(d.ganho)} de descanso, ${dias(d.total)} de descanso no total. " +
            "${dias(d.antes)} antes e ${d.depois} depois. ${diasPorTipo(d)}Toque para abrir."
    }

    /**
     * "Fim de semana: 07, 08, 14 e 15 de fevereiro. Feriado: 16, 17 e 18 de fevereiro. " (com espaço no fim).
     * Diz QUAIS dias são de cada tipo, já que a cor não é a única pista (nem a única acessível). Dias das
     * próprias férias não entram; férias coladas de outro período aparecem como "Outras férias".
     */
    private fun diasPorTipo(d: DescansoFerias): String {
        val porTipo = d.dias
            .filter { it.tipo != TipoDiaDescanso.FERIAS || it.data < d.inicio || it.data > d.fim }
            .groupBy({ it.tipo }, { it.data })
        return TipoDiaDescanso.entries.mapNotNull { tipo ->
            porTipo[tipo]?.let { datas -> "${nomeNaDescricao(tipo)}: ${listarDias(datas.sorted())}. " }
        }.joinToString("")
    }

    private fun nomeNaDescricao(tipo: TipoDiaDescanso) = when (tipo) {
        TipoDiaDescanso.FERIAS -> "Outras férias"
        TipoDiaDescanso.FIM_DE_SEMANA -> "Fim de semana"
        TipoDiaDescanso.FERIADO -> "Feriado"
        TipoDiaDescanso.BANCO_DE_HORAS -> "Banco de horas"
        TipoDiaDescanso.FOLGA -> "Folga"
        TipoDiaDescanso.FALTA_JUSTIFICADA -> "Falta justificada ou atestado"
    }

    /** "07, 08 e 14 de fevereiro"; se passar por mais de um mês, "30/01 e 02/02". */
    private fun listarDias(datas: List<LocalDate>): String {
        val mesmoMes = datas.map { it.year to it.month }.toSet().size == 1
        val itens = datas.map { if (mesmoMes) it.format(DIA) else it.format(DATA_CURTA) }
        val lista = if (itens.size == 1) itens.first() else itens.dropLast(1).joinToString(", ") + " e " + itens.last()
        return if (mesmoMes) "$lista de ${datas.first().month.getDisplayName(TextStyle.FULL, PT_BR)}" else lista
    }

    private fun dias(n: Int) = if (n == 1) "1 dia" else "$n dias"

    fun rotulo(tipo: TipoDiaDescanso): String = when (tipo) {
        TipoDiaDescanso.FERIAS -> "Férias"
        TipoDiaDescanso.FIM_DE_SEMANA -> "Fim de semana / sem expediente"
        TipoDiaDescanso.FERIADO -> "Feriado / ponte"
        TipoDiaDescanso.BANCO_DE_HORAS -> "Banco de horas"
        TipoDiaDescanso.FOLGA -> "Folga / day off"
        TipoDiaDescanso.FALTA_JUSTIFICADA -> "Falta justificada / atestado"
    }

    /**
     * Código de duas letras mostrado em cada quadrado e na legenda: o tipo do dia não depende da cor
     * (que varia por tema e some em alguns). FÉ férias, FS fim de semana, FR feriado, BH banco de horas,
     * FO folga, FJ falta justificada.
     */
    fun codigo(tipo: TipoDiaDescanso): String = when (tipo) {
        TipoDiaDescanso.FERIAS -> "FÉ"
        TipoDiaDescanso.FIM_DE_SEMANA -> "FS"
        TipoDiaDescanso.FERIADO -> "FR"
        TipoDiaDescanso.BANCO_DE_HORAS -> "BH"
        TipoDiaDescanso.FOLGA -> "FO"
        TipoDiaDescanso.FALTA_JUSTIFICADA -> "FJ"
    }

    /** "BH · Banco de horas" */
    fun rotuloLegenda(tipo: TipoDiaDescanso): String = "${codigo(tipo)} · ${rotulo(tipo)}"

    fun aquisitivo(c: CicloFerias): String = "${c.inicioAquisitivo.format(DATA_COMPLETA)} a ${c.fimAquisitivo.format(DATA_COMPLETA)}"

    /** O concessivo começa no dia seguinte ao fim do aquisitivo. */
    fun concessivo(c: CicloFerias): String = "${c.fimAquisitivo.plusDays(1).format(DATA_COMPLETA)} a ${c.fimConcessivo.format(DATA_COMPLETA)}"
}
