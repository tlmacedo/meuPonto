// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosCanvas.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun MeuPontoLineChart(
    serie: SerieGraficoUi,
    pontoSelecionado: PontoGraficoUi?,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = chartColors()
    // Mesmo fundo do cartão do gráfico (surfaceContainerHigh), para o rótulo de referência não ser riscado.
    val fundoCartao = MaterialTheme.colorScheme.surfaceContainerHigh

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
                    cap = StrokeCap.Round,
                    // Referência/zero em tracejado neutro: não depende de cor para ser lida.
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                )
                referenceLabelInfo =
                    Triple(refLabel, size.width - rightPad, y + 9.sp.toPx() * 0.38f)
            }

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

            val porSinal = serie.tipo.pintaPorSinal()

            // Acima do zero: verde-água só nos tipos por sinal; nos demais, a cor da linha a 10%.
            drawContext.canvas.save()
            drawContext.canvas.clipRect(
                androidx.compose.ui.geometry.Rect(leftPad, topPad, size.width - rightPad, yZero)
            )
            drawPath(
                path = fillPathPos,
                color = if (porSinal) colors.areaPositiva else colors.areaNeutra
            )
            drawContext.canvas.restore()

            // Abaixo do zero: vermelho só nos tipos por sinal.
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
                color = if (porSinal) colors.areaNegativa else colors.areaNeutra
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

                // Tooltip: data + value (balão neutro com valor na cor da linha)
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
                    color = colors.tooltipData.toArgb()
                    textSize = 10.sp.toPx()
                    textAlign = Paint.Align.CENTER
                }
                // Balão neutro do tema (sem cor fixa e sem sombra), com borda fina.
                val tooltipBgPaint = Paint().apply {
                    isAntiAlias = true
                    color = colors.tooltip.toArgb()
                }
                val tooltipBordaPaint = Paint().apply {
                    isAntiAlias = true
                    style = Paint.Style.STROKE
                    strokeWidth = 1.dp.toPx()
                    color = colors.tooltipBorda.toArgb()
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
                    canvas.nativeCanvas.drawRoundRect(
                        tooltipX, tooltipY,
                        tooltipX + tooltipW, tooltipY + tooltipH,
                        tooltipRadius, tooltipRadius,
                        tooltipBordaPaint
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
                    color = colors.tooltip,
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
