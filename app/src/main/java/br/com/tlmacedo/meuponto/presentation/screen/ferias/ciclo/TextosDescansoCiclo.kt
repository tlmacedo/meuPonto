package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Textos puros do descanso das férias no detalhe do ciclo (testáveis sem Compose). */
object TextosDescansoCiclo {
    const val INDISPONIVEL = "Descanso indisponível no momento."
    const val TITULO_LEGENDA = "Legenda"

    private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
    private val DATA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)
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
            "${dias(d.antes)} antes e ${d.depois} depois. Toque para abrir."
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

    fun aquisitivo(c: CicloFerias): String = "${c.inicioAquisitivo.format(DATA_COMPLETA)} a ${c.fimAquisitivo.format(DATA_COMPLETA)}"

    /** O concessivo começa no dia seguinte ao fim do aquisitivo. */
    fun concessivo(c: CicloFerias): String = "${c.fimAquisitivo.plusDays(1).format(DATA_COMPLETA)} a ${c.fimConcessivo.format(DATA_COMPLETA)}"
}
