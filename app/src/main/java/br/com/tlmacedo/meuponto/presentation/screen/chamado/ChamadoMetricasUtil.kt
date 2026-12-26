// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/chamado/ChamadoMetricasUtil.kt
package br.com.tlmacedo.meuponto.presentation.screen.chamado

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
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
): List<Pair<Int, Long>> = when { // primeiro item: @StringRes do rótulo
    status == StatusChamado.RESOLVIDO && metricas.tempoResolucaoSegundos != null -> buildList {
        add(R.string.chamado_metrica_resolvido_em to metricas.tempoResolucaoSegundos * 1000)
        metricas.tempoParaFecharSegundos?.let { add(R.string.chamado_metrica_fechado_em to it * 1000) }
    }

    status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO && metricas.tempoParaVersaoSegundos != null ->
        listOf(R.string.chamado_metrica_versao_liberada_em to metricas.tempoParaVersaoSegundos * 1000)

    metricas.tempoResolucaoSegundos != null ->
        listOf(R.string.chamado_metrica_resolvido_em to metricas.tempoResolucaoSegundos * 1000)

    else ->
        listOf(R.string.chamado_metrica_aberto_ha to tempoAbertoMillisAoVivo)
}

fun formatarDuracaoMetricaChamado(resources: Resources, millis: Long): String {
    val totalMinutos = (millis / 60_000L).coerceAtLeast(0L)
    val dias = totalMinutos / (24 * 60)
    val horas = (totalMinutos % (24 * 60)) / 60
    val minutos = totalMinutos % 60

    return when {
        dias > 0 -> resources.getString(R.string.chamado_duracao_dias, dias, horas)
        horas > 0 -> resources.getString(R.string.chamado_duracao_horas, horas, minutos)
        else -> resources.getString(R.string.chamado_duracao_minutos, minutos)
    }
}
