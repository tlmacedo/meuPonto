// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryPeriodo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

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
    val descricaoFormatada: String
        get() = if (diaInicioFechamento == 1) {
            dataInicio.format(DateFormatters.MES_ANO).replaceFirstChar { it.uppercase() }
        } else {
            "${dataInicio.format(DateFormatters.DATA)} a ${dataFim.format(DateFormatters.DATA)}"
        }

    val descricaoCurta: String
        get() {
            val locale = Locale.forLanguageTag("pt-BR")
            return if (diaInicioFechamento == 1) {
                val formatter = DateTimeFormatter.ofPattern("MMM/yyyy", locale)
                dataInicio.format(formatter).replaceFirstChar { it.uppercase() }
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

    fun periodoAnterior() = fromPeriodoRH(dataInicio.minusDays(1), diaInicioFechamento)
    fun proximoPeriodo() = fromPeriodoRH(dataFim.plusDays(1), diaInicioFechamento)
}
