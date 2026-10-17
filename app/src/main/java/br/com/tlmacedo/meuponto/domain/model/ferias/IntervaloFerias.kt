package br.com.tlmacedo.meuponto.domain.model.ferias

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Intervalo de férias em dias corridos, com início e fim inclusivos. */
data class IntervaloFerias(val inicio: LocalDate, val fim: LocalDate) {
    val dias: Int get() = (ChronoUnit.DAYS.between(inicio, fim) + 1).toInt()
}
