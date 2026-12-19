package br.com.tlmacedo.meuponto.presentation.components.campos

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Um dia da grade do calendário; [doMes] é falso nos dias de fora, que só completam a primeira e a última semana. */
data class DiaGrade(val data: LocalDate, val doMes: Boolean)

/** Uma linha da grade: o rótulo `Wxx` vale para todos os dias dela. */
data class SemanaGrade(val rotulo: String, val dias: List<DiaGrade>)

/**
 * Monta as semanas do [mes] no idioma pedido (primeiro dia da semana e numeração por [FormatoCampos]).
 * Código puro, sem Compose, para testar na JVM.
 */
fun gradeDoMes(mes: YearMonth, locale: Locale): List<SemanaGrade> {
    val primeiroDia = FormatoCampos.primeiroDiaDaSemana(locale)
    val primeiroDoMes = mes.atDay(1)
    // Recua até o primeiro dia da semana que contém o dia 1.
    val deslocamento = (primeiroDoMes.dayOfWeek.value - primeiroDia.value + 7) % 7
    val inicio = primeiroDoMes.minusDays(deslocamento.toLong())
    val ultimoDoMes = mes.atEndOfMonth()
    val semanas = ChronoUnit.DAYS.between(inicio, ultimoDoMes).toInt() / 7 + 1
    return List(semanas) { s ->
        val primeiroDaLinha = inicio.plusDays(7L * s)
        SemanaGrade(
            rotulo = FormatoCampos.rotuloDaSemana(primeiroDaLinha, locale),
            dias = List(7) { d ->
                val data = primeiroDaLinha.plusDays(d.toLong())
                DiaGrade(data, doMes = YearMonth.from(data) == mes)
            },
        )
    }
}
