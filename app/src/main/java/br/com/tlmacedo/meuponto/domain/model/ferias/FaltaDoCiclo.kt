package br.com.tlmacedo.meuponto.domain.model.ferias

import java.time.LocalDate

/**
 * Uma falta injustificada que entra na contagem de um ciclo, já recortada ao período aquisitivo.
 * Uma ausência de vários dias é uma única linha: [primeiroDia] e [ultimoDia] são os extremos
 * dentro do período e [dias] a quantidade de dias (inclusiva) que ela soma na contagem.
 */
data class FaltaDoCiclo(
    val ausenciaId: Long,
    val primeiroDia: LocalDate,
    val ultimoDia: LocalDate,
    val dias: Int,
    /** Observação da ausência, quando houver. */
    val motivo: String?
)
