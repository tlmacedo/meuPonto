package br.com.tlmacedo.meuponto.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/** Natureza de um movimento de conciliação de excedente. */
enum class TipoMovimentoConciliacao { PAGO, RESTITUIDO, PENDENTE, TOLERANCIA_REVERTIDA }

/** Categoria da hora conciliada. */
enum class CategoriaHora { DIURNA, NOTURNA, TOLERANCIA }

/**
 * Movimento de conciliação entre o excedente retido pelo app e o extrato oficial.
 *
 * [chaveIdempotencia] é única: reaplicar a mesma conciliação não duplica o movimento.
 * [revertidoEm] não nulo indica movimento desfeito (não entra nas somas).
 */
data class ConciliacaoMovimento(
    val id: Long = 0,
    val empregoId: Long,
    val dataReferencia: LocalDate,
    val categoria: CategoriaHora,
    val tipo: TipoMovimentoConciliacao,
    val minutos: Int,
    val chaveIdempotencia: String,
    val extratoEventoId: Long?,
    val competencia: String?,
    val justificativa: String,
    val ajusteSaldoId: Long?,
    val criadoEm: LocalDateTime,
    val revertidoEm: LocalDateTime?
)
