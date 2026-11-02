// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistorySaldoIndisponivel.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado

/** Texto exibido no lugar do saldo quando ele não pôde ser calculado. */
internal const val TRACO_SALDO_INDISPONIVEL = "—"

/** Descrição de acessibilidade dos cartões de saldo quando indisponível. */
internal const val DESCRICAO_SALDO_INDISPONIVEL = "Saldo indisponível"

/** Aviso curto do cabeçalho do resumo quando o saldo inicial não pôde ser calculado. */
internal const val AVISO_SALDO_INICIAL_INDISPONIVEL = "Não foi possível calcular o saldo inicial."

/**
 * Saldo formatado ou "—" quando indisponível. Indisponível nunca vira "0h00" real: um zero
 * inventado esconderia do usuário que o cálculo falhou.
 */
internal fun textoSaldoOuTraco(minutos: Int?, indisponivel: Boolean): String =
    if (indisponivel || minutos == null) TRACO_SALDO_INDISPONIVEL
    else minutos.toLong().minutosParaSaldoFormatado()
