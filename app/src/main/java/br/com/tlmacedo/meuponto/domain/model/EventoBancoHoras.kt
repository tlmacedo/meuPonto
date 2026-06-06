package br.com.tlmacedo.meuponto.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Evento contábil da timeline do banco de horas.
 *
 * Este modelo NÃO substitui o ponto.
 * Ele representa marcos históricos como zeramento de ciclo e ajustes.
 */
data class EventoBancoHoras(
    val id: Long = 0,
    val empregoId: Long,
    val dataHoraEvento: LocalDateTime,
    val tipoEvento: TipoEventoBancoHoras,
    val saldoAnteriorMinutos: Int,
    val saldoNovoMinutos: Int,
    val motivo: String,
    val observacao: String? = null,
    val referenciaCicloInicio: LocalDate? = null,
    val referenciaCicloFim: LocalDate? = null,
    val automatico: Boolean = false,
    val criadoEm: LocalDateTime = LocalDateTime.now(),
    val atualizadoEm: LocalDateTime = LocalDateTime.now()
) {
    val deltaMinutos: Int
        get() = saldoNovoMinutos - saldoAnteriorMinutos

    val isZeramento: Boolean
        get() = tipoEvento == TipoEventoBancoHoras.ZERAMENTO_CICLO

    fun podeSerCriadoNoInstante(dataHoraAtual: LocalDateTime = LocalDateTime.now()): Boolean =
        !dataHoraEvento.isAfter(dataHoraAtual)
}
