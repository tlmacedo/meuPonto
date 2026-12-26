// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/MesRh.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.YearMonth

/**
 * Mês de RH que contém [data]: vai do dia [diaInicio] (no mês da data ou no anterior) até o dia
 * anterior ao início do mês seguinte. O dia de início é limitado a 1..28, como em [PeriodoHistorico]
 * (ex.: início 31 vale 28). Com [diaInicio] igual a 1 é o mês civil.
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
    mes.atDay(diaInicio.coerceIn(1, 28))

/**
 * Rótulo curto do intervalo no cabeçalho do Histórico: mês de RH `dd/MM a dd/MM` (ex.: 11/10 a 10/11);
 * no ciclo do banco o ano entra ([rotuloIntervaloCiclo]).
 */
fun PeriodoHistorico.rotuloIntervalo(res: Resources): String =
    if (ehCiclo) rotuloIntervaloCiclo(res)
    else res.getString(
        R.string.historico_intervalo_de_datas,
        dataInicio.format(DateFormatters.DATA_CURTA), dataFim.format(DateFormatters.DATA_CURTA)
    )

/** Intervalo do ciclo do banco com ano de 2 dígitos: `dd/MM/yy a dd/MM/yy` (ex.: 11/08/26 a 10/02/27). */
fun PeriodoHistorico.rotuloIntervaloCiclo(res: Resources): String = res.getString(
    R.string.historico_intervalo_de_datas,
    dataInicio.format(DateFormatters.DATA_CURTA_ANO_2D), dataFim.format(DateFormatters.DATA_CURTA_ANO_2D)
)

/** Nome do mês de RH (o mês civil em que ele começa), ex.: "Outubro de 2026". */
fun PeriodoHistorico.nomeDoMes(): String =
    dataInicio.format(DateFormatters.MES_ANO).replaceFirstChar { it.uppercase() }
