package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Natureza de um movimento de conciliação de excedente.
 *
 * Regras de cada tipo ficam aqui para que casos de uso e repositório não repitam `when` com `else`
 * (um tipo novo quebra a compilação em vez de cair em silêncio no caso "zero").
 */
enum class TipoMovimentoConciliacao {
    PAGO, RESTITUIDO, PENDENTE, TOLERANCIA_REVERTIDA;

    /** Consome o retido do dia. PENDENTE é só registro e TOLERANCIA_REVERTIDA só ajusta o saldo. */
    val consomeRetido: Boolean
        get() = when (this) {
            PAGO, RESTITUIDO -> true
            PENDENTE, TOLERANCIA_REVERTIDA -> false
        }

    /**
     * Variação no banco de horas (minutos, com sinal) que o movimento gera: RESTITUIDO soma,
     * TOLERANCIA_REVERTIDA subtrai, PAGO e PENDENTE não mexem no saldo (devolvem 0).
     */
    fun deltaSaldo(minutos: Int): Int = when (this) {
        RESTITUIDO -> minutos
        TOLERANCIA_REVERTIDA -> -minutos
        PAGO, PENDENTE -> 0
    }

    /**
     * Regra tipo x categoria: a tolerância revertida só existe na categoria [CategoriaHora.TOLERANCIA]
     * (caso 16/10 do chamado). Os demais tipos aceitam qualquer categoria.
     */
    fun aceitaCategoria(categoria: CategoriaHora): Boolean = when (this) {
        TOLERANCIA_REVERTIDA -> categoria == CategoriaHora.TOLERANCIA
        PAGO, RESTITUIDO, PENDENTE -> true
    }
}

/** Categoria da hora conciliada. */
enum class CategoriaHora { DIURNA, NOTURNA, TOLERANCIA }

/**
 * Movimento de conciliação entre o excedente retido pelo app e o extrato oficial.
 *
 * [chaveIdempotencia] é única: reaplicar a mesma conciliação não duplica o movimento.
 * [revertidoEm] não nulo indica movimento desfeito (não entra nas somas).
 * Invariantes: [minutos] positivo e combinação tipo x categoria válida
 * ([TipoMovimentoConciliacao.aceitaCategoria]).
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
) {
    init {
        require(minutos > 0) { textoTecnico("Os minutos do movimento devem ser maiores que zero.") }
        require(tipo.aceitaCategoria(categoria)) { textoTecnico("Combinação inválida: $tipo não admite a categoria $categoria.") }
    }
}
