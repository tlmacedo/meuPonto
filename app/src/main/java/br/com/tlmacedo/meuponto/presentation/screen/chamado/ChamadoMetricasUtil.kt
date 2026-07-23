// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/chamado/ChamadoMetricasUtil.kt
package br.com.tlmacedo.meuponto.presentation.screen.chamado

import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoMetricas
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado

/**
 * Métrica(s) de andamento mais relevante(s) para exibir no momento, dado o
 * status do chamado (CHM-20260721-15B78882). Para RESOLVIDO, prioriza o tempo
 * até a equipe técnica resolver — nunca o tempo do usuário fechar — mas mostra
 * os dois lado a lado quando o usuário já fechou.
 */
fun metricasPrincipais(
    status: StatusChamado,
    metricas: ChamadoMetricas,
    tempoAbertoMillisAoVivo: Long,
): List<Pair<String, Long>> = when {
    status == StatusChamado.RESOLVIDO && metricas.tempoResolucaoSegundos != null -> buildList {
        add("Resolvido em" to metricas.tempoResolucaoSegundos * 1000)
        metricas.tempoParaFecharSegundos?.let { add("Fechado em" to it * 1000) }
    }

    status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO && metricas.tempoParaVersaoSegundos != null ->
        listOf("Versão liberada em" to metricas.tempoParaVersaoSegundos * 1000)

    metricas.tempoResolucaoSegundos != null ->
        listOf("Resolvido em" to metricas.tempoResolucaoSegundos * 1000)

    else ->
        listOf("Aberto há" to tempoAbertoMillisAoVivo)
}

fun formatarDuracaoMetricaChamado(millis: Long): String {
    val totalMinutos = (millis / 60_000L).coerceAtLeast(0L)
    val dias = totalMinutos / (24 * 60)
    val horas = (totalMinutos % (24 * 60)) / 60
    val minutos = totalMinutos % 60

    return when {
        dias > 0 -> "${dias}d ${horas}h"
        horas > 0 -> "${horas}h ${minutos}min"
        else -> "${minutos}min"
    }
}
