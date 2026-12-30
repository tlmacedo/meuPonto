package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Formata o contador da lista de chamados sem usar o padrão "chamado(s)".
 *
 * Manter essa regra isolada facilita testes unitários e evita regressões visuais
 * em telas com filtros aplicados.
 */
internal fun formatarResumoChamados(resources: Resources, totalFiltrado: Int, total: Int): String {
    return resources.getQuantityString(R.plurals.chamado_resumo_contagem, formaPlural(total), totalFiltrado, total)
}


/**
 * Resume os filtros aplicados na listagem de chamados.
 *
 * A tela mantém apenas o modal como ponto de edição dos filtros. Este texto
 * funciona como leitura rápida do estado atual, evitando duplicidade entre
 * combo de status e modal completo.
 */

internal fun formatarResumoFiltrosChamado(resources: Resources, filtros: ChamadoListFiltros): String {
    val partes = mutableListOf<String>()

    val statusNormalizado = normalizarStatusChamadoFiltro(filtros.status)
    if (!statusNormalizado.contains(ChamadoStatusFiltro.TODOS)) {
        partes += if (statusNormalizado.size == 1) {
            resources.getString(statusNormalizado.first().labelRes)
        } else {
            resources.getString(R.string.chamado_resumo_status, statusNormalizado.size)
        }
    }

    if (filtros.periodo != ChamadoPeriodoFiltro.TODOS) {
        partes += when (filtros.periodo) {
            ChamadoPeriodoFiltro.PERSONALIZADO -> {
                val inicial = filtros.dataInicial?.format(INPUT_DATE_FORMATTER)
                val final = filtros.dataFinal?.format(INPUT_DATE_FORMATTER)

                when {
                    inicial != null && final != null -> "$inicial–$final"
                    inicial != null -> resources.getString(R.string.chamado_resumo_desde, inicial)
                    final != null -> resources.getString(R.string.chamado_resumo_ate, final)
                    else -> resources.getString(R.string.chamado_personalizado)
                }
            }

            else -> resources.getString(filtros.periodo.labelRes)
        }
    }

    if (filtros.categorias.isNotEmpty()) {
        partes += if (filtros.categorias.size == 1) {
            resources.getString(filtros.categorias.first().rotuloRes())
        } else {
            resources.getString(R.string.chamado_resumo_categorias, filtros.categorias.size)
        }
    }

    if (filtros.prioridades.isNotEmpty()) {
        partes += if (filtros.prioridades.size == 1) {
            resources.getString(filtros.prioridades.first().rotuloRes())
        } else {
            resources.getString(R.string.chamado_resumo_prioridades, filtros.prioridades.size)
        }
    }

    if (filtros.ordenacao != OrdenacaoChamado.CRIACAO_DESC) {
        partes += resources.getString(
            R.string.chamado_resumo_ordem,
            resources.getString(filtros.ordenacao.campo.labelRes),
            resources.getString(filtros.ordenacao.direcao.labelRes),
        )
    }

    return if (partes.isEmpty()) {
        resources.getString(R.string.chamado_resumo_sem_filtros)
    } else {
        partes.joinToString(separator = " • ")
    }
}


/**
 * Formata a mensagem do card de filtros ativos com singular/plural correto.
 */
internal fun formatarMensagemFiltrosAtivos(resources: Resources, total: Int, totalFiltrado: Int): String {
    val ocultos = (total - totalFiltrado).coerceAtLeast(0)

    return if (ocultos > 0) {
        resources.getQuantityString(R.plurals.chamado_ocultos_pelos_filtros, formaPlural(ocultos), ocultos)
    } else {
        resources.getString(R.string.chamado_filtros_todos_visiveis)
    }
}

internal val INPUT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun parseDateOrNull(value: String): LocalDate? =
    try {
        if (value.isBlank()) null else LocalDate.parse(value, INPUT_DATE_FORMATTER)
    } catch (_: DateTimeParseException) {
        null
    }
