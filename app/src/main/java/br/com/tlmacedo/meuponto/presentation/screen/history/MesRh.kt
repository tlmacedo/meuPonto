// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/MesRh.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import java.time.LocalDate
import java.time.YearMonth

/**
 * Mês de RH que contém [data]: vai do dia [diaInicio] (no mês da data ou no anterior) até o dia
 * anterior ao início do mês seguinte. Quando [diaInicio] é maior que o mês, usa o último dia dele
 * (ex.: início 31 em fevereiro vale 28). Com [diaInicio] igual a 1 é o mês civil.
 */
fun mesRhDoDia(data: LocalDate, diaInicio: Int): PeriodoHistorico {
    val inicioNoMesDaData = inicioDoMesRh(YearMonth.from(data), diaInicio)
    val inicio = if (data >= inicioNoMesDaData) {
        inicioNoMesDaData
    } else {
        inicioDoMesRh(YearMonth.from(data).minusMonths(1), diaInicio)
    }
    val proximoInicio = inicioDoMesRh(YearMonth.from(inicio).plusMonths(1), diaInicio)
    return PeriodoHistorico(
        dataInicio = inicio,
        dataFim = proximoInicio.minusDays(1),
        diaInicioFechamento = diaInicio
    )
}

private fun inicioDoMesRh(mes: YearMonth, diaInicio: Int): LocalDate =
    mes.atDay(diaInicio.coerceIn(1, mes.lengthOfMonth()))
