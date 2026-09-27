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
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
fun GraficosModeToggle(
    state: GraficosUiState,
    onSelecionarModo: (ModoPeriodoGraficoUi) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.bancoHorasHabilitado) return

    val isBanco = state.modoPeriodo == ModoPeriodoGraficoUi.CICLO_BANCO

    Surface(
        onClick = {
            onSelecionarModo(
                if (isBanco) ModoPeriodoGraficoUi.MES_RH
                else ModoPeriodoGraficoUi.CICLO_BANCO
            )
        },
        shape = RoundedCornerShape(20.dp),
        color = if (isBanco) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (isBanco) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = if (isBanco) 4.dp else 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isBanco) Icons.Outlined.Payments else Icons.Outlined.Schedule,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isBanco) "Ciclo Banco" else "Mês RH",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraficosTipoDropdown(
    selecionado: TipoGraficoUi,
    onSelecionar: (TipoGraficoUi) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selecionado.titulo,
            onValueChange = {},
            readOnly = true,
            label = { Text("Tipo de informação") },
            leadingIcon = {
                Icon(imageVector = selecionado.icon(), contentDescription = null)
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            TipoGraficoUi.entries.forEach { tipo ->
                DropdownMenuItem(
                    text = { Text(tipo.titulo) },
                    onClick = {
                        onSelecionar(tipo)
                        expanded = false
                    },
                    leadingIcon = {
                        Icon(imageVector = tipo.icon(), contentDescription = null)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

@Composable
fun GraficoPrincipalCard(
    state: GraficosUiState,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
    onPontoAnterior: () -> Unit = {},
    onProximoPonto: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val serie = state.serie
    val ponto = state.pontoSelecionado ?: serie?.pontos?.lastOrNull()

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Header com Navegação de Data ─────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPontoAnterior) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronLeft,
                        contentDescription = "Ponto anterior"
                    )
                }

                Text(
                    text = ponto?.data?.format(
                        DateTimeFormatter.ofPattern(
                            "EEE, dd MMM yyyy",
                            Locale.forLanguageTag("pt-BR")
                        )
                    ) ?: "--",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )

                IconButton(onClick = onProximoPonto) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "Próximo ponto"
                    )
                }
            }

            // ── Resumo do Dia (Trab, Saldo, Banco) ───────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResumoDiaItem(
                    label = "Trab. no dia",
                    valor = ponto?.trabalhadoMinutos?.let { minutosParaDuracao(it) } ?: "--",
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                ResumoDiaItem(
                    label = "Saldo do dia",
                    valor = ponto?.saldoMinutos?.let { minutosParaSaldo(it) } ?: "--",
                    color = if ((ponto?.saldoMinutos ?: 0) >= 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                ResumoDiaItem(
                    label = "Banco de horas",
                    valor = ponto?.bancoMinutos?.let { minutosParaSaldo(it) } ?: "--",
                    color = if ((ponto?.bancoMinutos ?: 0) >= 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = state.tipoGrafico.titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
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
private fun ResumoDiaItem(
    label: String,
    valor: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = color
        )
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
                shape = RoundedCornerShape(20.dp)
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
    val fundoCartao = MaterialTheme.colorScheme.surfaceContainer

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
                color = colors.marker.toArgb()
                textSize = 12.sp.toPx()
                textAlign = Paint.Align.LEFT
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            // X-axis labels drawn INSIDE the chart bottom
            val eixoXPaint = Paint().apply {
                isAntiAlias = true
                color = colors.marker.toArgb()
                textSize = 12.sp.toPx()
                textAlign = Paint.Align.CENTER
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            // Horizontal grid lines and shaded background sectors
            val yAxisLabels = mutableListOf<Pair<Float, String>>()
            repeat(5) { idx ->
                val y = topPad + chartHeight * (idx / 4f)
                val valorMarcador = maxY - ((range * idx) / 4f).roundToInt()

                // Draw shaded background sectors (alternating rows)
                if (idx < 4 && idx % 2 != 0) {
                    val yNext = topPad + chartHeight * ((idx + 1) / 4f)
                    drawRect(
                        color = colors.marker.copy(alpha = 0.04f),
                        topLeft = Offset(leftPad, y),
                        size = Size(chartWidth, yNext - y)
                    )
                }

                drawLine(
                    color = colors.grid,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx()
                )

                yAxisLabels.add(y to formatarValorGrafico(serie.tipo, valorMarcador))
            }

            // X-axis labels at the bottom inside the chart
            val indicesEixoX = when {
                pontos.size <= 1 -> listOf(0)
                pontos.size == 2 -> listOf(0, 1)
                else -> listOf(0, pontos.lastIndex / 2, pontos.lastIndex).distinct()
            }

            val xAxisLabels = mutableListOf<Triple<Float, Float, String>>()
            indicesEixoX.forEach { pontoIndex ->
                val x = xOf(pontoIndex)

                drawLine(
                    color = colors.grid.copy(alpha = 0.40f),
                    start = Offset(x, topPad),
                    end = Offset(x, topPad + chartHeight),
                    strokeWidth = 1.dp.toPx()
                )

                xAxisLabels.add(
                    Triple(
                        x,
                        topPad + chartHeight + 14.dp.toPx(),
                        pontos[pontoIndex].data.format(
                            DateTimeFormatter.ofPattern("dd/MM", Locale.forLanguageTag("pt-BR"))
                        )
                    )
                )
            }

            // Reference line (jornada / zero) with label on right edge
            val refLabelPaint = Paint().apply {
                isAntiAlias = true
                color = colors.reference.copy(alpha = 0.90f).toArgb()
                textSize = 10.5.sp.toPx()
                textAlign = Paint.Align.RIGHT
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            var referenceLabelInfo: Triple<String, Float, Float>? = null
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
                referenceLabelInfo =
                    Triple(refLabel, size.width - rightPad, y + 9.sp.toPx() * 0.38f)
            }

            // Render Y-axis labels after all grid/reference lines to fix z-order

            val linePath = Path()
            val fillPathPos = Path()
            val fillPathNeg = Path()
            val yZero = yOf(serie.referenciaPadraoMinutos ?: 0)

            pontos.forEachIndexed { index, ponto ->
                val x = xOf(index)
                val y = yOf(ponto.valorMinutos)

                if (index == 0) {
                    linePath.moveTo(x, y)
                    fillPathPos.moveTo(x, yZero)
                    fillPathPos.lineTo(x, y)
                    fillPathNeg.moveTo(x, yZero)
                    fillPathNeg.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPathPos.lineTo(x, y)
                    fillPathNeg.lineTo(x, y)
                }
            }

            fillPathPos.lineTo(xOf(pontos.lastIndex), yZero)
            fillPathPos.close()
            fillPathNeg.lineTo(xOf(pontos.lastIndex), yZero)
            fillPathNeg.close()

            // Preenchimento esfumaçado Positivo (acima do zero)
            drawContext.canvas.save()
            drawContext.canvas.clipRect(
                androidx.compose.ui.geometry.Rect(leftPad, topPad, size.width - rightPad, yZero)
            )
            drawPath(
                path = fillPathPos,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.line.copy(alpha = 0.45f),
                        colors.line.copy(alpha = 0.10f)
                    ),
                    startY = topPad,
                    endY = yZero
                )
            )
            drawContext.canvas.restore()

            // Preenchimento esfumaçado Negativo (abaixo do zero) - Cor Diferente
            drawContext.canvas.save()
            drawContext.canvas.clipRect(
                androidx.compose.ui.geometry.Rect(
                    leftPad,
                    yZero,
                    size.width - rightPad,
                    topPad + chartHeight
                )
            )
            drawPath(
                path = fillPathNeg,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.reference.copy(alpha = 0.05f),
                        colors.reference.copy(alpha = 0.40f)
                    ),
                    startY = yZero,
                    endY = topPad + chartHeight
                )
            )
            drawContext.canvas.restore()

            // Main line
            drawPath(
                path = linePath,
                color = colors.line,
                style = Stroke(
                    width = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )

            pontoSelecionado?.let { selecionado ->
                val selectedIndex = pontos.indexOfFirst { it.data == selecionado.data }
                    .takeIf { it >= 0 }
                    ?: return@let

                val x = xOf(selectedIndex)
                val y = yOf(selecionado.valorMinutos)

                // Vertical crosshair line
                drawLine(
                    color = colors.marker.copy(alpha = 0.35f),
                    start = Offset(x, topPad),
                    end = Offset(x, topPad + chartHeight),
                    strokeWidth = 1.dp.toPx()
                )

                // Tooltip: data + value (white bubble with blue text)
                val valueLabel = formatarValorGrafico(serie.tipo, selecionado.valorMinutos)
                val dateLabel = selecionado.data.format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))
                )

                val tooltipValuePaint = Paint().apply {
                    isAntiAlias = true
                    color = colors.line.toArgb()
                    textSize = 12.sp.toPx()
                    textAlign = Paint.Align.CENTER
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                val tooltipDatePaint = Paint().apply {
                    isAntiAlias = true
                    color = colors.line.copy(alpha = 0.7f).toArgb()
                    textSize = 10.sp.toPx()
                    textAlign = Paint.Align.CENTER
                }
                val tooltipBgPaint = Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.WHITE
                    setShadowLayer(8f, 0f, 4f, android.graphics.Color.BLACK and 0x33FFFFFF)
                }

                val padH = 12.dp.toPx()
                val padV = 8.dp.toPx()
                val lineSpacing = 2.dp.toPx()
                val valueTextH = 12.sp.toPx()
                val dateTextH = 10.sp.toPx()

                val maxTextW = maxOf(
                    tooltipValuePaint.measureText(valueLabel),
                    tooltipDatePaint.measureText(dateLabel)
                )
                val tooltipW = maxTextW + padH * 2
                val tooltipH = valueTextH + dateTextH + lineSpacing + padV * 2
                val tooltipRadius = 10.dp.toPx()

                var tooltipX = x - tooltipW - 12.dp.toPx()
                if (tooltipX < leftPad) tooltipX = x + 12.dp.toPx()

                val tooltipY = (y - tooltipH / 2f).coerceIn(topPad, topPad + chartHeight - tooltipH)

                drawIntoCanvas { canvas ->
                    // Floating bubble
                    canvas.nativeCanvas.drawRoundRect(
                        tooltipX, tooltipY,
                        tooltipX + tooltipW, tooltipY + tooltipH,
                        tooltipRadius, tooltipRadius,
                        tooltipBgPaint
                    )
                    // Triangle pointer
                    val trianglePath = android.graphics.Path().apply {
                        if (tooltipX > x) {
                            moveTo(tooltipX, y)
                            lineTo(tooltipX + 6.dp.toPx(), y - 4.dp.toPx())
                            lineTo(tooltipX + 6.dp.toPx(), y + 4.dp.toPx())
                        } else {
                            moveTo(tooltipX + tooltipW, y)
                            lineTo(tooltipX + tooltipW - 6.dp.toPx(), y - 4.dp.toPx())
                            lineTo(tooltipX + tooltipW - 6.dp.toPx(), y + 4.dp.toPx())
                        }
                        close()
                    }
                    canvas.nativeCanvas.drawPath(trianglePath, tooltipBgPaint)

                    // Value Text (Top)
                    canvas.nativeCanvas.drawText(
                        valueLabel,
                        tooltipX + tooltipW / 2f,
                        tooltipY + padV + valueTextH * 0.85f,
                        tooltipValuePaint
                    )
                    // Date Text (Bottom)
                    canvas.nativeCanvas.drawText(
                        dateLabel,
                        tooltipX + tooltipW / 2f,
                        tooltipY + padV + valueTextH + lineSpacing + dateTextH * 0.85f,
                        tooltipDatePaint
                    )
                }

                // Inner dot on line
                drawCircle(color = colors.line, radius = 4.dp.toPx(), center = Offset(x, y))
                drawCircle(
                    color = androidx.compose.ui.graphics.Color.White,
                    radius = 2.dp.toPx(),
                    center = Offset(x, y)
                )
            }

            // Render ALL Chart labels (Y, X, Ref) at the end to fix z-order against lines/grid/tooltip
            drawIntoCanvas { canvas ->
                // Y Axis
                yAxisLabels.forEachIndexed { index, (y, label) ->
                    // Bottom label is drawn ABOVE the line to avoid collision with X axis
                    val yPos = if (index == yAxisLabels.lastIndex) y - 4.dp.toPx()
                    else y + 10.sp.toPx() * 0.8f + 2.dp.toPx()

                    canvas.nativeCanvas.drawText(
                        label,
                        leftPad + 4.dp.toPx(),
                        yPos,
                        eixoYPaint
                    )
                }
                // X Axis
                xAxisLabels.forEachIndexed { index, (x, y, label) ->
                    val paint = Paint(eixoXPaint)
                    val xPos = when (index) {
                        0 -> {
                            paint.textAlign = Paint.Align.LEFT
                            x + 4.dp.toPx()
                        }

                        xAxisLabels.lastIndex -> {
                            paint.textAlign = Paint.Align.RIGHT
                            x - 4.dp.toPx()
                        }

                        else -> x
                    }
                    canvas.nativeCanvas.drawText(label, xPos, y, paint)
                }
                // Reference — fundo opaco para o rótulo nunca ficar riscado pela linha de dados
                // quando o último valor da série coincide com a referência (ex.: saldo em 0h00).
                referenceLabelInfo?.let { (label, x, y) ->
                    val largura = refLabelPaint.measureText(label)
                    val metrics = refLabelPaint.fontMetrics
                    canvas.nativeCanvas.drawRect(
                        x - largura - 3.dp.toPx(),
                        y + metrics.ascent - 2.dp.toPx(),
                        x + 3.dp.toPx(),
                        y + metrics.descent + 2.dp.toPx(),
                        Paint().apply { color = fundoCartao.toArgb() }
                    )
                    canvas.nativeCanvas.drawText(label, x, y, refLabelPaint)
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
                shape = RoundedCornerShape(20.dp),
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
