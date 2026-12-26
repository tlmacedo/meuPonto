// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryPeriodo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Representa um período de exibição no histórico.
 */
data class PeriodoHistorico(
    val dataInicio: LocalDate,
    val dataFim: LocalDate,
    val diaInicioFechamento: Int = 1
) {
    fun descricaoFormatada(res: Resources): String =
        if (diaInicioFechamento == 1) {
            dataInicio.format(DateFormatters.MES_ANO).replaceFirstChar { it.uppercase() }
        } else {
            res.getString(
                R.string.historico_intervalo_de_datas,
                dataInicio.format(DateFormatters.DATA), dataFim.format(DateFormatters.DATA)
            )
        }

    val descricaoCurta: String
        get() {
            val locale = Locale.forLanguageTag("pt-BR")
            return if (diaInicioFechamento == 1) {
                val formatter = DateTimeFormatter.ofPattern("MMM/yyyy", locale)
                dataInicio.format(formatter).replaceFirstChar { it.uppercase() }
            } else if (ehCiclo) {
                // Com ano, para o nome do arquivo não se repetir entre ciclos de anos diferentes.
                "${dataInicio.format(DateFormatters.DATA_CURTA_ANO_2D)}-${dataFim.format(DateFormatters.DATA_CURTA_ANO_2D)}"
            } else {
                "${dataInicio.format(DateFormatters.DATA_CURTA)}-${dataFim.format(DateFormatters.DATA_CURTA)}"
            }
        }

    /** Total de dias no período completo (incluindo futuros) */
    val totalDias: Int
        get() = (dataFim.toEpochDay() - dataInicio.toEpochDay() + 1).toInt()

    /**
     * Total de dias até hoje (excluindo dias futuros).
     * Para períodos passados, retorna o total de dias.
     * Para períodos futuros, retorna 0.
     * Para o período atual, retorna apenas os dias até hoje.
     */
    val totalDiasAteHoje: Int
        get() {
            val hoje = LocalDate.now()
            return when {
                dataInicio.isAfter(hoje) -> 0
                dataFim.isBefore(hoje) || dataFim == hoje -> totalDias
                else -> (hoje.toEpochDay() - dataInicio.toEpochDay() + 1).toInt()
            }
        }

    val contemHoje: Boolean
        get() {
            val hoje = LocalDate.now()
            return !hoje.isBefore(dataInicio) && !hoje.isAfter(dataFim)
        }

    val isFuturo: Boolean get() = dataInicio.isAfter(LocalDate.now())
    val isPassado: Boolean get() = dataFim.isBefore(LocalDate.now())

    companion object {
        fun fromMesCalendario(dataReferencia: LocalDate): PeriodoHistorico {
            return PeriodoHistorico(
                dataInicio = dataReferencia.withDayOfMonth(1),
                dataFim = dataReferencia.withDayOfMonth(dataReferencia.lengthOfMonth()),
                diaInicioFechamento = 1
            )
        }

        fun fromPeriodoRH(dataReferencia: LocalDate, diaInicioFechamento: Int): PeriodoHistorico {
            val diaFechamento = diaInicioFechamento.coerceIn(1, 28)
            if (diaFechamento == 1) return fromMesCalendario(dataReferencia)

            val dataInicio = if (dataReferencia.dayOfMonth >= diaFechamento) {
                dataReferencia.withDayOfMonth(diaFechamento)
            } else {
                dataReferencia.minusMonths(1).withDayOfMonth(diaFechamento)
            }
            val dataFim = dataInicio.plusMonths(1).minusDays(1)

            return PeriodoHistorico(dataInicio, dataFim, diaFechamento)
        }

        fun periodoAtual(diaInicioFechamento: Int = 1) =
            fromPeriodoRH(LocalDate.now(), diaInicioFechamento)
    }

    /** Período do ciclo do banco (identificado por [DIA_FECHAMENTO_CICLO]), não do mês de RH. */
    val ehCiclo: Boolean get() = diaInicioFechamento == DIA_FECHAMENTO_CICLO

    fun periodoAnterior(): PeriodoHistorico {
        check(!ehCiclo) { "Período de ciclo do banco não tem período anterior calculado por mês de RH." }
        return fromPeriodoRH(dataInicio.minusDays(1), diaInicioFechamento)
    }

    fun proximoPeriodo(): PeriodoHistorico {
        check(!ehCiclo) { "Período de ciclo do banco não tem próximo período calculado por mês de RH." }
        return fromPeriodoRH(dataFim.plusDays(1), diaInicioFechamento)
    }
}

/** Indica se [data] está dentro do período, com as duas pontas incluídas. */
fun PeriodoHistorico.contem(data: LocalDate): Boolean =
    !data.isBefore(dataInicio) && !data.isAfter(dataFim)
