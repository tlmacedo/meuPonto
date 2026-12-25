package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Relatório em texto puro da importação, para a pessoa compartilhar. */
internal fun montarRelatorioImportacao(resources: Resources, resultado: ResultadoImportacaoPontoFacil): String {
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
    return buildString {
        appendLine(resources.getString(R.string.importar_relatorio_de_importacao, resultado.appOrigem))
        appendLine(resources.getString(R.string.importar_gerado_em, resultado.geradoEm))
        val inicio = resultado.periodoInicio?.format(fmt) ?: "?"
        val fim = resultado.periodoFim?.format(fmt) ?: "?"
        appendLine(resources.getString(R.string.importar_periodo_a, inicio, fim))
        appendLine()
        appendLine(resources.getString(R.string.importar_resumo))
        appendLine(resources.getString(R.string.importar_dias_processados_2, resultado.diasProcessados))
        appendLine(resources.getString(R.string.importar_batidas_importadas_2, resultado.pontosImportados))
        appendLine(resources.getString(R.string.importar_batidas_ignoradas, resultado.pontosIgnorados))
        appendLine(resources.getString(R.string.importar_ausencias_importadas_2, resultado.ausenciasImportadas))
        appendLine(resources.getString(R.string.importar_ausencias_ignoradas, resultado.ausenciasIgnoradas))
        appendLine(resources.getString(R.string.importar_eventos_de_banco_criados, resultado.eventosBancoImportados))
        appendLine(resources.getString(R.string.importar_anotacoes_aprovadas, resultado.anotacoesImportadas))
        appendLine(resources.getString(R.string.importar_pendencias_resolvidas_2, resultado.pendenciasResolvidas))
        appendLine(
            resources.getString(R.string.importar_itens_ignorados_pelo_usuario, resultado.itensIgnoradosPeloUsuario),
        )
        appendLine()
        appendLine(resources.getString(R.string.importar_recalculo))
        appendLine(resources.getString(R.string.importar_dias_recalculados, resultado.diasRecalculados))
        appendLine(resources.getString(R.string.importar_pontos_recalculados, resultado.pontosRecalculados))
        appendLine(
            resources.getString(R.string.importar_hora_considerada_atualizada, resultado.pontosComHoraConsideradaAtualizada),
        )
        if (resultado.temPendencias) {
            appendLine()
            appendLine(resources.getString(R.string.importar_pendencias_abertas, resultado.pendencias.size))
            resultado.pendencias.forEach { p ->
                appendLine("[${p.data.format(fmt)}] [${p.tipo.name}] ${p.descricao}")
            }
        }
        if (resultado.auditoria.isNotEmpty()) {
            appendLine()
            appendLine(resources.getString(R.string.importar_auditoria_2, resultado.auditoria.size))
            resultado.auditoria.forEach { item ->
                appendLine("[${item.data.format(fmt)}] ${item.acao} | ${item.valorOriginal.orEmpty()} -> ${item.valorAplicado.orEmpty()}")
            }
        }
        if (resultado.temErros) {
            appendLine()
            appendLine(resources.getString(R.string.importar_erros_2, resultado.erros.size))
            resultado.erros.forEach { e ->
                val data = e.data?.format(fmt) ?: "—"
                appendLine("[$data] ${e.descricao}")
            }
        }
    }.trimEnd()
}
