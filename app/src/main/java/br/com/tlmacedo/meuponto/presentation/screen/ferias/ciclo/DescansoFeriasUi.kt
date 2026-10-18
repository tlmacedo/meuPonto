package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.warningContainerColor

/**
 * Aparência de cada tipo de dia, só com cores do tema (verde e vermelho são reservados à entrada e saída).
 * A cor não é a única pista: a legenda traz o nome, a faixa mantém a ordem dos dias (férias no meio,
 * descanso nas pontas), banco de horas e falta justificada têm contorno e a linha traz "antes N · depois M".
 */
private class EstiloDia(val fundo: Color, val texto: Color, val contorno: Color? = null)

@Composable
private fun estiloDe(tipo: TipoDiaDescanso): EstiloDia {
    val cores = MaterialTheme.colorScheme
    return when (tipo) {
        TipoDiaDescanso.FERIAS -> EstiloDia(cores.primary, cores.onPrimary)
        TipoDiaDescanso.FIM_DE_SEMANA -> EstiloDia(cores.outlineVariant, cores.onSurface)
        TipoDiaDescanso.FERIADO -> EstiloDia(warningContainerColor(), cores.onTertiaryContainer)
        TipoDiaDescanso.BANCO_DE_HORAS -> EstiloDia(MaterialTheme.appColors.indigoContainer, MaterialTheme.appColors.indigo, MaterialTheme.appColors.indigo)
        TipoDiaDescanso.FOLGA -> EstiloDia(cores.primaryContainer, cores.onPrimaryContainer)
        TipoDiaDescanso.FALTA_JUSTIFICADA -> EstiloDia(cores.surface, cores.onSurface, cores.outline)
    }
}

@Composable
private fun Quadrado(estilo: EstiloDia, modifier: Modifier = Modifier, conteudo: @Composable () -> Unit = {}) {
    val forma = MaterialTheme.shapes.extraSmall
    Box(
        modifier = modifier
            .background(estilo.fundo, forma)
            .let { if (estilo.contorno != null) it.border(BorderStroke(1.dp, estilo.contorno), forma) else it },
        contentAlignment = Alignment.Center
    ) { conteudo() }
}

/**
 * Um quadrado por dia do calendário, do primeiro dia de descanso antes ao último depois, com o número do dia.
 * Quebra em várias linhas em telas estreitas ou com fonte grande; o quadrado cresce com o texto, sem cortá-lo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FaixaDescanso(descanso: DescansoFerias, modifier: Modifier = Modifier) {
    FlowRow(
        // Os quadrados são decorativos: o resumo da linha (descrição do cartão) diz tudo ao leitor de tela.
        modifier = modifier.clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        descanso.dias.forEach { dia ->
            val estilo = estiloDe(dia.tipo)
            Quadrado(estilo, Modifier.defaultMinSize(minWidth = 28.dp, minHeight = 28.dp).padding(horizontal = 4.dp, vertical = 2.dp)) {
                Text(
                    text = dia.data.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (dia.tipo == TipoDiaDescanso.FERIAS) FontWeight.Bold else FontWeight.Normal,
                    color = estilo.texto
                )
            }
        }
    }
}

/** Legenda única do ciclo, só com os tipos que aparecem nas faixas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegendaDescanso(descanso: DescansoDoCiclo, modifier: Modifier = Modifier) {
    val tipos = descanso.tiposPresentes
    if (tipos.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tipos.forEach { tipo ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Quadrado(estiloDe(tipo), Modifier.size(16.dp))
                Text(
                    text = TextosDescansoCiclo.rotulo(tipo),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Conteúdo da linha de um período com descanso: texto, faixa e "antes N · depois M". */
@Composable
fun ConteudoPeriodoComDescanso(descanso: DescansoFerias, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(TextosDescansoCiclo.linhaFerias(descanso), style = MaterialTheme.typography.bodyMedium)
        FaixaDescanso(descanso)
        Text(
            TextosDescansoCiclo.antesDepois(descanso),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
