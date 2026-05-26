// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosComponents.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
private data class ChartColors(
    val line: androidx.compose.ui.graphics.Color,
    val fillTop: androidx.compose.ui.graphics.Color,
    val fillBottom: androidx.compose.ui.graphics.Color,
    val reference: androidx.compose.ui.graphics.Color,
    val grid: androidx.compose.ui.graphics.Color,
    val marker: androidx.compose.ui.graphics.Color,
    val tooltip: androidx.compose.ui.graphics.Color,
    val tooltipText: androidx.compose.ui.graphics.Color
)

@Composable
private fun chartColors(): ChartColors {
    val scheme = MaterialTheme.colorScheme
    return ChartColors(
        line = scheme.primary,
        fillTop = scheme.primary.copy(alpha = 0.35f),
        fillBottom = scheme.primary.copy(alpha = 0.04f),
        reference = scheme.error,
        grid = scheme.outlineVariant.copy(alpha = 0.35f),
        marker = scheme.onSurface,
        tooltip = scheme.surfaceContainerHighest,
        tooltipText = scheme.onSurface
    )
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
fun GraficoPrincipalCard(
    state: GraficosUiState,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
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
            Column(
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

            if (!state.dadosReais) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Não foi possível carregar dados reais. Verifique os registros e tente novamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (serie == null || serie.pontos.isEmpty()) {
                EmptyGrafico()
            } else {
                ChartAxisLegend(serie = serie)

                MeuPontoLineChart(
                    serie = serie,
                    pontoSelecionado = state.pontoSelecionado,
                    onSelecionarPonto = onSelecionarPonto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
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
private fun ChartAxisLegend(
    serie: SerieGraficoUi
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Eixo X: dias do período selecionado",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Eixo Y: ${eixoYDescricao(serie.tipo)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        serie.referenciaPadraoMinutos?.let {
            Text(
                text = "Linha de referência: ${formatarValorGrafico(serie.tipo, it)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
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
                    // Helper: convert X pixel to nearest data point
                    fun xToPonto(x: Float): PontoGraficoUi? {
                        val pontos = serie.pontos
                        if (pontos.isEmpty()) return null
                        val hPad = 4.dp.toPx()
                        val chartW = size.width - hPad * 2
                        val index = (((x - hPad) / chartW) * (pontos.size - 1))
                            .roundToInt()
                            .coerceIn(0, pontos.lastIndex)
                        return pontos[index]
                    }

                    detectTapGestures { tap ->
                        onSelecionarPonto(xToPonto(tap.x))
                    }
                }
                .pointerInput(serie.pontos) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val pontos = serie.pontos
                            if (pontos.isEmpty()) return@detectDragGestures
                            val hPad = 4.dp.toPx()
                            val chartW = size.width - hPad * 2
                            val index = (((offset.x - hPad) / chartW) * (pontos.size - 1))
                                .roundToInt()
                                .coerceIn(0, pontos.lastIndex)
                            onSelecionarPonto(pontos[index])
                        },
                        onDrag = { change, _ ->
                            val pontos = serie.pontos
                            if (pontos.isEmpty()) return@detectDragGestures
                            val hPad = 4.dp.toPx()
                            val chartW = size.width - hPad * 2
                            val index = (((change.position.x - hPad) / chartW) * (pontos.size - 1))
                                .roundToInt()
                                .coerceIn(0, pontos.lastIndex)
                            onSelecionarPonto(pontos[index])
                        }
                    )
                }
        ) {
            val pontos = serie.pontos
            if (pontos.isEmpty()) return@Canvas

            // Chart fills full width - labels drawn INSIDE the plot area
            val leftPad = 4.dp.toPx()
            val rightPad = 4.dp.toPx()
            val topPad = 16.dp.toPx()
            val bottomPad = 36.dp.toPx()

            val chartWidth = size.width - leftPad - rightPad
            val chartHeight = size.height - topPad - bottomPad

            val valores =
                pontos.map { it.valorMinutos } + listOfNotNull(serie.referenciaPadraoMinutos)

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

            // Y-axis labels drawn INSIDE the chart (top-left aligned)
            val eixoYPaint = Paint().apply {
                isAntiAlias = true
                color = colors.marker.copy(alpha = 0.60f).toArgb()
                textSize = 9.sp.toPx()
                textAlign = Paint.Align.LEFT
            }

            // X-axis labels drawn INSIDE the chart bottom
            val eixoXPaint = Paint().apply {
                isAntiAlias = true
                color = colors.marker.copy(alpha = 0.60f).toArgb()
                textSize = 9.sp.toPx()
                textAlign = Paint.Align.CENTER
            }

            // Horizontal grid lines (labels drawn later to fix z-order)
            val yAxisLabels = mutableListOf<Pair<Float, String>>()
            repeat(5) { idx ->
                val y = topPad + chartHeight * (idx / 4f)
                val valorMarcador = maxY - ((range * idx) / 4f).roundToInt()

                drawLine(
                    color = colors.grid,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx()
                )

                if (idx < 4) {
                    yAxisLabels.add(y to formatarValorGrafico(serie.tipo, valorMarcador))
                }
            }

            // X-axis labels at the bottom inside the chart
            val indicesEixoX = when {
                pontos.size <= 1 -> listOf(0)
                pontos.size == 2 -> listOf(0, 1)
                else -> listOf(0, pontos.lastIndex / 2, pontos.lastIndex).distinct()
            }

            indicesEixoX.forEach { pontoIndex ->
                val x = xOf(pontoIndex)

                drawLine(
                    color = colors.grid.copy(alpha = 0.40f),
                    start = Offset(x, topPad),
                    end = Offset(x, topPad + chartHeight),
                    strokeWidth = 1.dp.toPx()
                )

                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(
                        pontos[pontoIndex].data.format(
                            DateTimeFormatter.ofPattern("dd/MM", Locale.forLanguageTag("pt-BR"))
                        ),
                        x,
                        topPad + chartHeight + 14.dp.toPx(),
                        eixoXPaint
                    )
                }
            }

            // Reference line (jornada / zero) with label on right edge
            val refLabelPaint = Paint().apply {
                isAntiAlias = true
                color = colors.reference.copy(alpha = 0.90f).toArgb()
                textSize = 9.sp.toPx()
                textAlign = Paint.Align.RIGHT
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            serie.referenciaPadraoMinutos?.let { ref ->
                val y = yOf(ref)
                val refLabel = formatarValorGrafico(serie.tipo, ref)
                val labelW = refLabelPaint.measureText(refLabel)
                val lineEnd = size.width - rightPad - labelW - 4.dp.toPx()
                drawLine(
                    color = colors.reference,
                    start = Offset(leftPad, y),
                    end = Offset(lineEnd, y),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(
                        refLabel,
                        size.width - rightPad,
                        y + 9.sp.toPx() * 0.38f,
                        refLabelPaint
                    )
                }
            }

            // Render Y-axis labels after all grid/reference lines to fix z-order
            drawIntoCanvas { canvas ->
                yAxisLabels.forEach { (y, label) ->
                    canvas.nativeCanvas.drawText(
                        label,
                        leftPad + 4.dp.toPx(),
                        y + 10.sp.toPx() * 0.9f + 2.dp.toPx(),
                        eixoYPaint
                    )
                }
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

            // Gradient fill under the line
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(colors.fillTop, colors.fillBottom),
                    startY = topPad,
                    endY = topPad + chartHeight
                )
            )

            // Main line
            drawPath(
                path = linePath,
                color = colors.line,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )

            // Selected point: vertical crosshair + circle + floating tooltip
            pontoSelecionado?.let { selecionado ->
                val selectedIndex = pontos.indexOfFirst { it.data == selecionado.data }
                    .takeIf { it >= 0 }
                    ?: return@let

                val x = xOf(selectedIndex)
                val y = yOf(selecionado.valorMinutos)

                // Vertical crosshair
                drawLine(
                    color = colors.marker.copy(alpha = 0.5f),
                    start = Offset(x, topPad),
                    end = Offset(x, topPad + chartHeight),
                    strokeWidth = 1.2.dp.toPx()
                )

                // Outer glow
                drawCircle(
                    color = colors.line.copy(alpha = 0.20f),
                    radius = 14.dp.toPx(),
                    center = Offset(x, y)
                )

                // Inner dot
                drawCircle(color = colors.line, radius = 5.dp.toPx(), center = Offset(x, y))
                drawCircle(color = colors.marker, radius = 2.5.dp.toPx(), center = Offset(x, y))

                // Tooltip: date + value on two lines
                val dateLabel = selecionado.data.format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))
                )
                val valueLabel = formatarValorGrafico(serie.tipo, selecionado.valorMinutos)

                val datePaint = Paint().apply {
                    isAntiAlias = true
                    color = colors.tooltipText.copy(alpha = 0.75f).toArgb()
                    textSize = 10.sp.toPx()
                    textAlign = Paint.Align.CENTER
                }
                val valuePaint = Paint().apply {
                    isAntiAlias = true
                    color = colors.tooltipText.toArgb()
                    textSize = 12.sp.toPx()
                    textAlign = Paint.Align.CENTER
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                val tooltipBgPaint = Paint().apply {
                    isAntiAlias = true
                    color = colors.tooltip.toArgb()
                }

                val lineSpacing = 3.dp.toPx()
                val dateH = 10.sp.toPx()
                val valueH = 12.sp.toPx()
                val contentH = dateH + lineSpacing + valueH
                val maxTextW =
                    maxOf(datePaint.measureText(dateLabel), valuePaint.measureText(valueLabel))
                val padH = 10.dp.toPx()
                val padV = 7.dp.toPx()
                val tooltipW = maxTextW + padH * 2
                val tooltipH = contentH + padV * 2
                val tooltipRadius = 8.dp.toPx()

                var tooltipX = x - tooltipW / 2f
                tooltipX = tooltipX.coerceIn(leftPad, size.width - rightPad - tooltipW)
                val tooltipY = (y - 14.dp.toPx() - tooltipH - 6.dp.toPx()).coerceAtLeast(topPad)
                val centerX = tooltipX + tooltipW / 2f

                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawRoundRect(
                        tooltipX, tooltipY,
                        tooltipX + tooltipW, tooltipY + tooltipH,
                        tooltipRadius, tooltipRadius,
                        tooltipBgPaint
                    )
                    // Date line
                    canvas.nativeCanvas.drawText(
                        dateLabel,
                        centerX,
                        tooltipY + padV + dateH * 0.85f,
                        datePaint
                    )
                    // Value line
                    canvas.nativeCanvas.drawText(
                        valueLabel,
                        centerX,
                        tooltipY + padV + dateH + lineSpacing + valueH * 0.85f,
                        valuePaint
                    )
                }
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
                        text = "${it.data.formatarDataCurta()} • ${
                            formatarValorGrafico(
                                serie.tipo,
                                it.valorMinutos
                            )
                        }",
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

private fun eixoYDescricao(tipo: TipoGraficoUi): String {
    return when (tipo) {
        TipoGraficoUi.PRIMEIRO_PONTO -> "horário do primeiro ponto"
        TipoGraficoUi.ULTIMO_PONTO -> "horário do último ponto"
        TipoGraficoUi.TRABALHADO_NO_DIA -> "tempo trabalhado no dia"
        TipoGraficoUi.SALDO_DO_DIA -> "saldo diário em horas"
        TipoGraficoUi.BANCO_DE_HORAS -> "saldo acumulado do banco de horas"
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
