package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import br.com.tlmacedo.meuponto.presentation.theme.appColors

/**
 * Aparência de cada tipo de dia, só com cores do tema (verde e vermelho são reservados à entrada e saída;
 * por isso o feriado usa o âmbar de aviso, não o terciário, que em alguns temas é vinho).
 *
 * A cor NUNCA é a única pista, porque em vários temas (Escuro, Premium) as cores de tipos vizinhos quase
 * se igualam. Cada tipo tem também: um código de duas letras no quadrado (repetido na legenda) e um estilo
 * de borda próprio. Em tons de cinza: FÉ é o quadrado cheio e escuro; FS tem contorno fino contínuo;
 * FR contorno grosso contínuo; BH contorno tracejado; FO contorno fino contínuo mais forte (cor primária);
 * FJ contorno tracejado fino. O código é o que decide.
 */
private class EstiloDia(
    val fundo: Color,
    val texto: Color,
    val contorno: Color? = null,
    val larguraContorno: Dp = 1.dp,
    val tracejado: Boolean = false
)

@Composable
private fun estiloDe(tipo: TipoDiaDescanso): EstiloDia {
    val cores = MaterialTheme.colorScheme
    val app = MaterialTheme.appColors
    return when (tipo) {
        TipoDiaDescanso.FERIAS -> EstiloDia(cores.primary, cores.onPrimary)
        TipoDiaDescanso.FIM_DE_SEMANA -> EstiloDia(cores.surface, cores.onSurface, cores.outline)
        TipoDiaDescanso.FERIADO -> EstiloDia(app.warningContainer, app.onWarningContainer, app.onWarningContainer, 2.dp)
        TipoDiaDescanso.BANCO_DE_HORAS -> EstiloDia(app.indigoContainer, cores.onSurface, app.indigo, 1.5.dp, tracejado = true)
        TipoDiaDescanso.FOLGA -> EstiloDia(cores.primaryContainer, cores.onPrimaryContainer, cores.primary)
        TipoDiaDescanso.FALTA_JUSTIFICADA -> EstiloDia(cores.surfaceContainerHighest, cores.onSurface, cores.outline, 1.5.dp, tracejado = true)
    }
}

/** Quadrado com fundo e contorno (contínuo ou tracejado) do tipo; o conteúdo vai centralizado. */
@Composable
private fun Quadrado(tipo: TipoDiaDescanso, modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    val estilo = estiloDe(tipo)
    val forma = MaterialTheme.shapes.extraSmall
    Box(
        modifier = modifier
            .background(estilo.fundo, forma)
            .drawBehind {
                val cor = estilo.contorno ?: return@drawBehind
                val largura = estilo.larguraContorno.toPx()
                val raio = (forma.topStart.toPx(size, this)).coerceAtLeast(0f)
                drawRoundRect(
                    color = cor,
                    topLeft = Offset(largura / 2, largura / 2),
                    size = Size(size.width - largura, size.height - largura),
                    cornerRadius = CornerRadius(raio),
                    style = Stroke(
                        width = largura,
                        pathEffect = if (estilo.tracejado) PathEffect.dashPathEffect(floatArrayOf(largura * 3, largura * 2)) else null
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) { conteudo() }
}

/** Número do dia (opcional) e código do tipo, empilhados. */
@Composable
private fun ConteudoQuadrado(tipo: TipoDiaDescanso, numero: Int?) {
    val estilo = estiloDe(tipo)
    // O respiro fica DENTRO do quadrado (o fundo e o contorno cobrem o padding), para o texto não encostar na borda.
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)) {
        if (numero != null) {
            Text(
                text = numero.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (tipo == TipoDiaDescanso.FERIAS) FontWeight.Bold else FontWeight.Normal,
                color = estilo.texto
            )
        }
        Text(
            text = stringResource(TextosDescansoCiclo.codigo(tipo)),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = estilo.texto
        )
    }
}

/**
 * Um quadrado por dia do calendário, do primeiro dia de descanso antes ao último depois, com o número do dia
 * e o código do tipo. Quebra em várias linhas em telas estreitas ou com fonte grande; o quadrado cresce com o
 * texto, sem cortá-lo.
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
            Quadrado(
                dia.tipo,
                Modifier.defaultMinSize(minWidth = 36.dp, minHeight = 44.dp)
            ) { ConteudoQuadrado(dia.tipo, dia.data.dayOfMonth) }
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
                // Mesmo quadrado da faixa (cor, contorno e código), só sem o número do dia.
                Quadrado(tipo, Modifier.defaultMinSize(minWidth = 28.dp, minHeight = 24.dp)) {
                    ConteudoQuadrado(tipo, numero = null)
                }
                Text(
                    text = stringResource(TextosDescansoCiclo.rotulo(tipo)),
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
    val res = LocalContext.current.resources
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(TextosDescansoCiclo.linhaFerias(res, descanso), style = MaterialTheme.typography.bodyMedium)
        FaixaDescanso(descanso)
        Text(
            TextosDescansoCiclo.antesDepois(res, descanso),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
