// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistorySaldoIndisponivel.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado

/** Texto exibido no lugar do saldo quando ele não pôde ser calculado. */
internal const val TRACO_SALDO_INDISPONIVEL = "—"

/**
 * Saldo formatado ou "—" quando indisponível. Indisponível nunca vira "0h00" real: um zero
 * inventado esconderia do usuário que o cálculo falhou.
 */
internal fun textoSaldoOuTraco(minutos: Int?, indisponivel: Boolean): String =
    if (indisponivel || minutos == null) TRACO_SALDO_INDISPONIVEL
    else minutos.toLong().minutosParaSaldoFormatado()
