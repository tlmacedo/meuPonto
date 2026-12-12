package br.com.tlmacedo.meuponto.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/** Evento do extrato oficial (espelho da empresa) importado para conciliação de excedentes. */
data class ExtratoOficialEvento(
    val id: Long = 0,
    val empregoId: Long,
    val data: LocalDate,
    val codigoEvento: String,
    val descricao: String,
    val minutosCredito: Int,
    val minutosDebito: Int,
    val saldoOficialMin: Int?,
    val statusOficial: String,
    val criadoEm: LocalDateTime
)
