// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryJanela.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Quantos meses além de uma ponta da janela um salto ainda amplia a janela (preservando os meses
 * intermediários). Acima disso a janela é reposicionada ao redor do alvo, para não carregar (e
 * calcular o saldo de) todos os meses do caminho.
 */
internal const val LIMITE_SALTO_MESES: Long = 6

/** Janela contínua de meses carregados, do mais antigo ao mais recente. */
data class JanelaMeses(val maisAntigo: YearMonth, val maisRecente: YearMonth) {
    init {
        require(maisAntigo <= maisRecente) {
            "Janela de meses invertida: o mês mais antigo ($maisAntigo) é posterior ao mais recente ($maisRecente)"
        }
    }
}

/** Janela inicial do Histórico: os [MESES_ANTERIORES_INICIAIS] meses anteriores a [atual] até ele. */
internal fun janelaInicial(atual: YearMonth = YearMonth.now()): JanelaMeses =
    JanelaMeses(atual.minusMonths(MESES_ANTERIORES_INICIAIS), atual)

/**
 * Janela que passa a incluir [alvo]: se ele já está dentro, nada muda; se está a até
 * [LIMITE_SALTO_MESES] de uma ponta, a janela cresce até ele; mais longe que isso, ela vira uma
 * janela de 3 meses ao redor do alvo (limitada a [ultimoPermitido] no futuro e a [primeiroPermitido] no passado), continua contígua.
 */
internal fun JanelaMeses.incluindo(
    alvoPedido: YearMonth,
    ultimoPermitido: YearMonth,
    primeiroPermitido: YearMonth? = null
): JanelaMeses {
    // Alvo antes do limite do passado: usa o próprio limite, para a janela nunca ficar invertida nem
    // passar do que a admissão permite.
    val alvo = maxOf(alvoPedido, primeiroPermitido ?: alvoPedido)
    val distancia = when {
        alvo < maisAntigo -> ChronoUnit.MONTHS.between(alvo, maisAntigo)
        alvo > maisRecente -> ChronoUnit.MONTHS.between(maisRecente, alvo)
        else -> 0L
    }
    return when {
        distancia == 0L -> this
        distancia <= LIMITE_SALTO_MESES ->
            JanelaMeses(minOf(maisAntigo, alvo), maxOf(maisRecente, alvo))
        else -> {
            val inicio = maxOf(alvo.minusMonths(1), primeiroPermitido ?: alvo.minusMonths(1))
            val fim = maxOf(alvo, minOf(alvo.plusMonths(1), ultimoPermitido))
            JanelaMeses(inicio, fim)
        }
    }
}
