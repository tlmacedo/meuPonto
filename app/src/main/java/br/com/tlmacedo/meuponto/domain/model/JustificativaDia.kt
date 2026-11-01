package br.com.tlmacedo.meuponto.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/** Justificativa de um dia útil sem ponto: o dia vale 0h em vez de contar como falta. */
data class JustificativaDia(
    val empregoId: Long,
    val data: LocalDate,
    val motivo: String,
    val criadoEm: LocalDateTime
)
