package br.com.tlmacedo.meuponto.domain.usecase.cargo

import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlin.math.abs

/**
 * Cálculos puros de cargos e salários (sem Android, sem repositório).
 *
 * Regras: o valor gravado é a verdade; o percentual é guardado com precisão
 * de 8 casas (exibido com 2) para que `valorPorPercentual(base, percentual)`
 * volte exatamente ao valor gravado. Premiação não entra na base.
 */
object CalculosSalariais {

    /** Diferença máxima, em reais, tolerada entre o esperado e o gravado. */
    const val TOLERANCIA_DIVERGENCIA = 0.01

    /** Item mínimo da cascata; [chave] identifica o item para quem chama. */
    data class ItemCascata(
        val chave: Long,
        val data: LocalDate,
        val tipo: TipoAjusteSalarial,
        val valor: Double?,
        val percentual: Double?
    )

    data class DivergenciaCascata(
        val base: Double,
        val percentual: Double,
        val esperado: Double,
        val gravado: Double
    ) {
        val diferenca: Double get() = arredondar(gravado - esperado)
    }

    fun arredondar(valor: Double): Double =
        BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).toDouble()

    fun valorPorPercentual(base: Double, percentual: Double): Double =
        BigDecimal.valueOf(base)
            .multiply(BigDecimal.ONE.add(BigDecimal.valueOf(percentual).movePointLeft(2)))
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()

    /** Percentual com precisão de 8 casas; nulo quando a base não é positiva. */
    fun percentualPorValor(base: Double, valor: Double): Double? {
        if (base <= 0.0) return null
        return BigDecimal.valueOf((valor / base - 1.0) * 100.0)
            .setScale(8, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun centavosDe(valor: Double): Long =
        BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()

    fun paraDouble(centavos: Long): Double =
        BigDecimal.valueOf(centavos).movePointLeft(2).toDouble()

    /**
     * Salário vigente imediatamente antes do item [chave]: o último valor de
     * item que altera salário e vem antes dele na ordem por data (estável: na
     * mesma data vale a ordem da lista); sem anterior, o salário inicial.
     */
    fun baseAntesDe(salarioInicial: Double, itens: List<ItemCascata>, chave: Long): Double {
        var base = salarioInicial
        for (item in itens.sortedBy { it.data }) {
            if (item.chave == chave) return base
            val valor = item.valor
            if (item.tipo.alteraSalario && valor != null) base = valor
        }
        return base
    }

    /** Divergências por [ItemCascata.chave]; vazio quando a cascata está coerente. */
    fun divergencias(salarioInicial: Double, itens: List<ItemCascata>): Map<Long, DivergenciaCascata> {
        val resultado = mutableMapOf<Long, DivergenciaCascata>()
        var base = salarioInicial
        for (item in itens.sortedBy { it.data }) {
            if (!item.tipo.alteraSalario) continue
            val valor = item.valor ?: continue
            val percentual = item.percentual
            if (percentual != null) {
                val esperado = valorPorPercentual(base, percentual)
                if (abs(esperado - valor) > TOLERANCIA_DIVERGENCIA + 1e-9) {
                    resultado[item.chave] = DivergenciaCascata(base, percentual, esperado, valor)
                }
            }
            base = valor
        }
        return resultado
    }

    /** Salário em [data]: último ajuste que altera salário até a data; senão o inicial. */
    fun salarioVigente(salarioInicial: Double, ajustes: List<AjusteSalarial>, data: LocalDate): Double =
        ajustes
            .filter { it.alteraSalario && !it.dataAjuste.isAfter(data) }
            .maxWithOrNull(compareBy<AjusteSalarial>({ it.dataAjuste }, { it.id }))
            ?.novoSalario
            ?: salarioInicial

    /** Salário exibido para um cargo: em "hoje", limitado ao término do cargo se já encerrado. */
    fun salarioVigenteDoCargo(cargo: HistoricoCargo, ajustes: List<AjusteSalarial>, hoje: LocalDate): Double {
        val referencia = cargo.dataFim?.takeIf { it.isBefore(hoje) } ?: hoje
        return salarioVigente(cargo.salarioInicial, ajustes, referencia)
    }
}

fun AjusteSalarial.paraItemCascata(chave: Long = id): CalculosSalariais.ItemCascata =
    CalculosSalariais.ItemCascata(
        chave = chave,
        data = dataAjuste,
        tipo = tipo,
        valor = novoSalario,
        percentual = percentual
    )
