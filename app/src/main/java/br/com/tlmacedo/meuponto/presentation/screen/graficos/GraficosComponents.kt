// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosComponents.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
private data class ChartColors(
    val line: androidx.compose.ui.graphics.Color,
    val fill: androidx.compose.ui.graphics.Color,
    val reference: androidx.compose.ui.graphics.Color,
    val grid: androidx.compose.ui.graphics.Color,
    val marker: androidx.compose.ui.graphics.Color,
    val positive: androidx.compose.ui.graphics.Color,
    val negative: androidx.compose.ui.graphics.Color
)

@Composable
private fun chartColors(): ChartColors {
    val scheme = MaterialTheme.colorScheme
    return ChartColors(
        line = scheme.primary,
        fill = scheme.primary.copy(alpha = 0.16f),
        reference = scheme.error,
        grid = scheme.outlineVariant.copy(alpha = 0.45f),
        marker = scheme.onSurface,
        positive = scheme.tertiary,
        negative = scheme.error
    )
}

@Composable
fun GraficosResumoHeader(
    state: GraficosUiState,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = state.apelidoEmprego,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResumoMiniCard(
                    resumo = state.resumoTrabalhado,
                    modifier = Modifier.weight(1f)
                )
                ResumoMiniCard(
                    resumo = state.resumoSaldoDia,
                    modifier = Modifier.weight(1f)
                )
                ResumoMiniCard(
                    resumo = state.resumoBancoHoras,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ResumoMiniCard(
    resumo: ResumoGraficoUi,
    modifier: Modifier = Modifier
) {
    val color = when (resumo.positivo) {
        true -> MaterialTheme.colorScheme.tertiary
        false -> MaterialTheme.colorScheme.error
        null -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = resumo.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = resumo.valor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = color
            )
        }
    }
}

@Composable
fun GraficosPeriodoControls(
    state: GraficosUiState,
    onSelecionarModo: (ModoPeriodoGraficoUi) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Período de análise",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            val opcoes = ModoPeriodoGraficoUi.entries
                .filter { it != ModoPeriodoGraficoUi.CICLO_BANCO || state.bancoHorasHabilitado }

            opcoes.forEachIndexed { index, modo ->
                SegmentedButton(
                    selected = state.modoPeriodo == modo,
                    onClick = { onSelecionarModo(modo) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = opcoes.size
                    )
                ) {
                    Text(modo.titulo)
                }
            }
        }

        state.periodo?.let {
            Text(
                text = "${it.inicio.formatarDataCurta()} até ${it.fim.formatarDataCurta()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraficosTipoChips(
    selecionado: TipoGraficoUi,
    onSelecionar: (TipoGraficoUi) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TipoGraficoUi.entries.forEach { tipo ->
            FilterChip(
                selected = tipo == selecionado,
                onClick = { onSelecionar(tipo) },
                label = { Text(tipo.titulo) },
                leadingIcon = if (tipo == selecionado) {
                    {
                        Icon(
                            imageVector = tipo.icon(),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    null
                }
            )
        }
    }
}

@Composable
fun TipoGraficoBottomSheet(
    selecionado: TipoGraficoUi,
    onDismiss: () -> Unit,
    onSelecionar: (TipoGraficoUi) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(bottom = 32.dp)
        ) {
            Text(
                text = "Tipo de gráfico",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )

            TipoGraficoUi.entries.forEach { tipo ->
                ListItem(
                    headlineContent = {
                        Text(
                            text = tipo.titulo,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    supportingContent = { Text(tipo.descricao) },
                    leadingContent = {
                        RadioButton(
                            selected = selecionado == tipo,
                            onClick = { onSelecionar(tipo) }
                        )
                    },
                    trailingContent = {
                        Icon(
                            imageVector = tipo.icon(),
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.clickable { onSelecionar(tipo) }
                )
            }
        }
    }
}

@Composable
fun GraficoPrincipalCard(
    state: GraficosUiState,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
    onAbrirTipo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val serie = state.serie

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = state.tipoGrafico.titulo,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = state.tipoGrafico.descricao,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AssistChip(
                    onClick = onAbrirTipo,
                    label = { Text("Alterar") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.FilterAlt,
                            contentDescription = null
                        )
                    }
                )
            }

            if (serie == null || serie.pontos.isEmpty()) {
                EmptyGrafico()
            } else {
                MeuPontoLineChart(
                    serie = serie,
                    pontoSelecionado = state.pontoSelecionado,
                    onSelecionarPonto = onSelecionarPonto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                GraficoRodape(
                    serie = serie,
                    pontoSelecionado = state.pontoSelecionado
                )
            }
        }
    }
}

@Composable
private fun EmptyGrafico() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                shape = RoundedCornerShape(22.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Sem dados para este período",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun MeuPontoLineChart(
    serie: SerieGraficoUi,
    pontoSelecionado: PontoGraficoUi?,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = chartColors()

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(serie.pontos) {
                    detectTapGestures { tap ->
                        val pontos = serie.pontos
                        if (pontos.isEmpty()) {
                            onSelecionarPonto(null)
                            return@detectTapGestures
                        }

                        val horizontalPadding = 28.dp.toPx()
                        val chartWidth = size.width - horizontalPadding * 2
                        val index = (((tap.x - horizontalPadding) / chartWidth) * (pontos.size - 1))
                            .roundToInt()
                            .coerceIn(0, pontos.lastIndex)

                        onSelecionarPonto(pontos[index])
                    }
                }
        ) {
            val pontos = serie.pontos
            if (pontos.isEmpty()) return@Canvas

            val leftPad = 36.dp.toPx()
            val rightPad = 18.dp.toPx()
            val topPad = 18.dp.toPx()
            val bottomPad = 34.dp.toPx()

            val chartWidth = size.width - leftPad - rightPad
            val chartHeight = size.height - topPad - bottomPad

            val valores = pontos.map { it.valorMinutos } +
                listOfNotNull(serie.referenciaPadraoMinutos)

            val minBase = valores.minOrNull() ?: 0
            val maxBase = valores.maxOrNull() ?: 1
            val margem = ((maxBase - minBase).coerceAtLeast(60) * 0.18f).roundToInt()

            val minY = minBase - margem
            val maxY = maxBase + margem
            val range = (maxY - minY).coerceAtLeast(1)

            fun xOf(index: Int): Float {
                if (pontos.size == 1) return leftPad + chartWidth / 2f
                return leftPad + chartWidth * (index.toFloat() / (pontos.size - 1).toFloat())
            }

            fun yOf(valor: Int): Float {
                val progress = (valor - minY).toFloat() / range.toFloat()
                return topPad + chartHeight * (1f - progress)
            }

            repeat(5) { index ->
                val y = topPad + chartHeight * (index / 4f)
                drawLine(
                    color = colors.grid,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            repeat(4) { index ->
                val x = leftPad + chartWidth * (index / 3f)
                drawLine(
                    color = colors.grid.copy(alpha = 0.55f),
                    start = Offset(x, topPad),
                    end = Offset(x, topPad + chartHeight),
                    strokeWidth = 1.dp.toPx()
                )
            }

            serie.referenciaPadraoMinutos?.let { ref ->
                val y = yOf(ref)
                drawLine(
                    color = colors.reference,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val linePath = Path()
            val fillPath = Path()

            pontos.forEachIndexed { index, ponto ->
                val x = xOf(index)
                val y = yOf(ponto.valorMinutos)

                if (index == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, topPad + chartHeight)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }

            fillPath.lineTo(xOf(pontos.lastIndex), topPad + chartHeight)
            fillPath.close()

            drawPath(
                path = fillPath,
                color = colors.fill
            )

            drawPath(
                path = linePath,
                color = colors.line,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )

            pontoSelecionado?.let { selecionado ->
                val selectedIndex = pontos.indexOfFirst { it.data == selecionado.data }
                    .takeIf { it >= 0 }
                    ?: return@let

                val x = xOf(selectedIndex)
                val y = yOf(selecionado.valorMinutos)

                drawLine(
                    color = colors.marker.copy(alpha = 0.45f),
                    start = Offset(x, topPad),
                    end = Offset(x, topPad + chartHeight),
                    strokeWidth = 1.4.dp.toPx()
                )

                drawCircle(
                    color = colors.line,
                    radius = 6.dp.toPx(),
                    center = Offset(x, y)
                )

                drawCircle(
                    color = colors.marker.copy(alpha = 0.18f),
                    radius = 14.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
private fun GraficoRodape(
    serie: SerieGraficoUi,
    pontoSelecionado: PontoGraficoUi?
) {
    val minimo = serie.minimo
    val maximo = serie.maximo

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        pontoSelecionado?.let {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${it.data.formatarDataCurta()} • ${formatarValorGrafico(serie.tipo, it.valorMinutos)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            InfoMinMax(
                label = "Mín.",
                ponto = minimo,
                tipo = serie.tipo
            )
            InfoMinMax(
                label = "Máx.",
                ponto = maximo,
                tipo = serie.tipo
            )
        }
    }
}

@Composable
private fun InfoMinMax(
    label: String,
    ponto: PontoGraficoUi?,
    tipo: TipoGraficoUi
) {
    Column(
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = ponto?.data?.formatarDataCurta() ?: "--",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = ponto?.let { formatarValorGrafico(tipo, it.valorMinutos) } ?: "--",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

fun TipoGraficoUi.icon(): ImageVector {
    return when (this) {
        TipoGraficoUi.PRIMEIRO_PONTO -> Icons.Outlined.Schedule
        TipoGraficoUi.ULTIMO_PONTO -> Icons.Outlined.Schedule
        TipoGraficoUi.TRABALHADO_NO_DIA -> Icons.Outlined.Analytics
        TipoGraficoUi.SALDO_DO_DIA -> Icons.Outlined.Timeline
        TipoGraficoUi.BANCO_DE_HORAS -> Icons.Outlined.Payments
    }
}

fun LocalDate.formatarDataCurta(): String {
    return format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")))
}

fun formatarValorGrafico(
    tipo: TipoGraficoUi,
    minutos: Int
): String {
    return when (tipo) {
        TipoGraficoUi.PRIMEIRO_PONTO,
        TipoGraficoUi.ULTIMO_PONTO -> minutosParaHoraRelogio(minutos)

        TipoGraficoUi.TRABALHADO_NO_DIA -> minutosParaDuracao(minutos)

        TipoGraficoUi.SALDO_DO_DIA,
        TipoGraficoUi.BANCO_DE_HORAS -> minutosParaSaldo(minutos)
    }
}

private fun minutosParaHoraRelogio(minutos: Int): String {
    val total = minutos.coerceIn(0, 24 * 60 - 1)
    val h = total / 60
    val m = total % 60
    return "%02d:%02d".format(h, m)
}

private fun minutosParaDuracao(minutos: Int): String {
    val sinal = if (minutos < 0) "-" else ""
    val absValue = abs(minutos)
    return "$sinal%02dh %02dm".format(absValue / 60, absValue % 60)
}

private fun minutosParaSaldo(minutos: Int): String {
    val sinal = if (minutos >= 0) "+" else "-"
    val absValue = abs(minutos)
    return "$sinal %02dh %02dm".format(absValue / 60, absValue % 60)
}
