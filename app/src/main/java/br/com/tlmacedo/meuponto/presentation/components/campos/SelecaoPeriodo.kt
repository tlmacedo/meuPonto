package br.com.tlmacedo.meuponto.presentation.components.campos

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Estado da escolha de um período no calendário padrão (código puro, testável na JVM).
 *
 * 1º toque marca o início; 2º marca o fim (se for antes do início, os dois trocam de lugar); 3º toque recomeça.
 */
data class SelecaoPeriodo(val inicio: LocalDate? = null, val fim: LocalDate? = null) {

    /** Período completo (início e fim definidos). */
    val completo: Boolean get() = inicio != null && fim != null

    /** Quantidade de dias, contando início e fim (inclusiva); nula enquanto o período está incompleto. */
    val totalDias: Int?
        get() = if (inicio != null && fim != null) ChronoUnit.DAYS.between(inicio, fim).toInt() + 1 else null

    fun tocar(data: LocalDate): SelecaoPeriodo = when {
        inicio == null || fim != null -> SelecaoPeriodo(inicio = data)
        data.isBefore(inicio) -> SelecaoPeriodo(inicio = data, fim = inicio)
        else -> SelecaoPeriodo(inicio = inicio, fim = data)
    }

    /** O dia está dentro da faixa (extremos inclusos). */
    fun contem(data: LocalDate): Boolean =
        inicio != null && fim != null && !data.isBefore(inicio) && !data.isAfter(fim)
}
