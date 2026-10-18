package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.FaltaDoCiclo
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Textos puros da folha "Faltas do período aquisitivo" (testáveis sem Compose). */
object TextosFaltasCiclo {
    const val TITULO = "Faltas do período aquisitivo"
    const val ACAO_ABRIR_DIA = "abrir o dia ›"
    const val VER_QUAIS = "ver quais ›"

    private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
    private val DATA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)
    private val DATA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM", PT_BR)

    fun subtitulo(ciclo: CicloFerias): String =
        "${ciclo.inicioAquisitivo.format(DATA_COMPLETA)} a ${ciclo.fimAquisitivo.format(DATA_COMPLETA)}" +
            " · só faltas injustificadas contam"

    /** "21/04/2026 · terça-feira" (um dia) ou "21/04 a 23/04 · 3 dias" (vários). */
    fun rotulo(falta: FaltaDoCiclo): String =
        if (falta.dias == 1 && falta.primeiroDia == falta.ultimoDia) {
            "${falta.primeiroDia.format(DATA_COMPLETA)} · ${falta.primeiroDia.dayOfWeek.getDisplayName(TextStyle.FULL, PT_BR)}"
        } else {
            "${falta.primeiroDia.format(DATA_CURTA)} a ${falta.ultimoDia.format(DATA_CURTA)} · ${falta.dias} dias"
        }

    fun descricaoAbrir(falta: FaltaDoCiclo): String = "Abrir o dia ${falta.primeiroDia.format(DATA_COMPLETA)}"

    fun total(dias: Int): String = "Total: $dias ${if (dias == 1) "dia" else "dias"}"

    fun avisoAjuste(faltasAjuste: Int?): String? =
        faltasAjuste?.let { "Você ajustou a contagem manualmente para $it; esse número vale no lugar da lista." }
}
