package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Formata o contador da lista de chamados sem usar o padrão "chamado(s)".
 *
 * Manter essa regra isolada facilita testes unitários e evita regressões visuais
 * em telas com filtros aplicados.
 */
internal fun formatarResumoChamados(totalFiltrado: Int, total: Int): String {
    return "$totalFiltrado de $total ${pluralChamado(total)}"
}


/**
 * Resume os filtros aplicados na listagem de chamados.
 *
 * A tela mantém apenas o modal como ponto de edição dos filtros. Este texto
 * funciona como leitura rápida do estado atual, evitando duplicidade entre
 * combo de status e modal completo.
 */

internal fun formatarResumoFiltrosChamado(filtros: ChamadoListFiltros): String {
    val partes = mutableListOf<String>()

    val statusNormalizado = normalizarStatusChamadoFiltro(filtros.status)
    if (!statusNormalizado.contains(ChamadoStatusFiltro.TODOS)) {
        partes += if (statusNormalizado.size == 1) {
            statusNormalizado.first().label
        } else {
            "Status: ${statusNormalizado.size}"
        }
    }

    if (filtros.periodo != ChamadoPeriodoFiltro.TODOS) {
        partes += when (filtros.periodo) {
            ChamadoPeriodoFiltro.PERSONALIZADO -> {
                val inicial = filtros.dataInicial?.format(INPUT_DATE_FORMATTER)
                val final = filtros.dataFinal?.format(INPUT_DATE_FORMATTER)

                when {
                    inicial != null && final != null -> "$inicial–$final"
                    inicial != null -> "Desde $inicial"
                    final != null -> "Até $final"
                    else -> "Personalizado"
                }
            }

            else -> filtros.periodo.label
        }
    }

    if (filtros.categorias.isNotEmpty()) {
        partes += if (filtros.categorias.size == 1) {
            filtros.categorias.first().label
        } else {
            "Cat.: ${filtros.categorias.size}"
        }
    }

    if (filtros.prioridades.isNotEmpty()) {
        partes += if (filtros.prioridades.size == 1) {
            filtros.prioridades.first().label
        } else {
            "Prio.: ${filtros.prioridades.size}"
        }
    }

    if (filtros.ordenacao != OrdenacaoChamado.CRIACAO_DESC) {
        partes += "Ordem: ${filtros.ordenacao.campo.label} • ${filtros.ordenacao.direcao.label}"
    }

    return if (partes.isEmpty()) {
        "Sem filtros ativos"
    } else {
        partes.joinToString(separator = " • ")
    }
}


/**
 * Formata a mensagem do card de filtros ativos com singular/plural correto.
 */
internal fun formatarMensagemFiltrosAtivos(total: Int, totalFiltrado: Int): String {
    val ocultos = (total - totalFiltrado).coerceAtLeast(0)

    return if (ocultos > 0) {
        "$ocultos ${pluralChamado(ocultos)} ${pluralOculto(ocultos)} pelos filtros aplicados."
    } else {
        "Filtros aplicados. Todos os chamados continuam visíveis."
    }
}

internal fun pluralChamado(quantidade: Int): String {
    return if (quantidade == 1) "chamado" else "chamados"
}

private fun pluralOculto(quantidade: Int): String {
    return if (quantidade == 1) "oculto" else "ocultos"
}

internal val INPUT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun parseDateOrNull(value: String): LocalDate? =
    try {
        if (value.isBlank()) null else LocalDate.parse(value, INPUT_DATE_FORMATTER)
    } catch (_: DateTimeParseException) {
        null
    }
