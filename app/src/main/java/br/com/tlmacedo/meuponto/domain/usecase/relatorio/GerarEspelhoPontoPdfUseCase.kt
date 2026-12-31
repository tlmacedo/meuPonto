// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.texto.plural
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStream
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.max

/**
 * Gera o espelho de ponto em PDF.
 *
 * Layout profissional compacto:
 * - Resumo do período aparece apenas na primeira página.
 * - Páginas seguintes usam cabeçalho compacto para reduzir quantidade de páginas.
 * - Dias são apresentados em blocos densos, com turnos aninhados em linhas.
 * - As informações contábeis continuam vindo do domínio.
 */
class GerarEspelhoPontoPdfUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: Textos
) {
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val localePtBR = Locale.forLanguageTag("pt-BR")

    fun execute(
        relatorio: GerarRelatorioMensalUseCase.RelatorioMensal,
        emprego: Emprego,
        outputStream: OutputStream
    ): Result<Unit> {
        return try {
            val document = PdfDocument()
            val paints = PdfPaints()
            val resumoTopo = calcularResumoTopo(relatorio)
            val consolidado = relatorio.dias.none { it.isFuturo }

            var pageNumber = 1
            var page = document.startPage(pageInfo(pageNumber))
            var canvas = page.canvas
            var y = drawHeader(
                canvas = canvas,
                paints = paints,
                relatorio = relatorio,
                emprego = emprego,
                pageNumber = pageNumber,
                resumoTopo = resumoTopo,
                consolidado = consolidado,
                showResumo = true
            )

            var bancoAcumulado = relatorio.saldoInicialBancoMinutos
            val eventosSaldoPorData = relatorio.eventosSaldo.groupBy { it.data }

            relatorio.dias.forEachIndexed { index, dia ->
                val saldoDiaParaBanco = if (dia.isFuturo) 0 else dia.saldoDiaMinutos
                val ajustesDiaParaBanco = if (dia.isFuturo) {
                    0
                } else {
                    eventosSaldoPorData[dia.data].orEmpty()
                        .filterNot { it.tipo.name.startsWith("ZERAR_BANCO") }.sumOf { it.minutos }
                }
                val bancoDepoisDoDia = bancoAcumulado + saldoDiaParaBanco + ajustesDiaParaBanco
                val dayHeight = estimateDayHeight(dia)

                if (y + dayHeight > PAGE_HEIGHT - PAGE_BOTTOM_MARGIN) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(pageInfo(pageNumber))
                    canvas = page.canvas
                    y = drawHeader(
                        canvas = canvas,
                        paints = paints,
                        relatorio = relatorio,
                        emprego = emprego,
                        pageNumber = pageNumber,
                        resumoTopo = resumoTopo,
                        consolidado = consolidado,
                        showResumo = false
                    )
                }

                y += drawDayBlock(
                    canvas = canvas,
                    paints = paints,
                    dia = dia,
                    bancoDepoisDoDia = bancoDepoisDoDia,
                    topY = y,
                    zebra = index % 2 == 0
                )

                bancoAcumulado = bancoDepoisDoDia
            }

            document.finishPage(page)
            document.writeTo(outputStream)
            document.close()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun pageInfo(pageNumber: Int): PdfDocument.PageInfo =
        PdfDocument.PageInfo.Builder(PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), pageNumber).create()

    private fun drawHeader(
        canvas: Canvas,
        paints: PdfPaints,
        relatorio: GerarRelatorioMensalUseCase.RelatorioMensal,
        emprego: Emprego,
        pageNumber: Int,
        resumoTopo: ResumoTopo,
        consolidado: Boolean,
        showResumo: Boolean
    ): Float {
        val linhasEventos = if (showResumo && relatorio.eventosSaldo.isNotEmpty()) {
            minOf(relatorio.eventosSaldo.size, 4) + if (relatorio.eventosSaldo.size > 4) 1 else 0
        } else {
            0
        }
        val eventosHeight = if (linhasEventos > 0) 18f + linhasEventos * 12f else 0f
        val cardBottom = if (showResumo) 132f + eventosHeight else 72f

        drawRoundedRect(
            canvas = canvas,
            rect = RectF(22f, 18f, PAGE_WIDTH - 22f, cardBottom),
            radius = 12f,
            paint = paints.headerCardBg
        )

        canvas.drawText(textos.de(relatorio.titulo).uppercase(), 36f, 38f, paints.title)
        canvas.drawText(textos.de(TextoPdfEspelho.EMPRESA.texto(emprego.nome)), 36f, 56f, paints.headerStrong)

        val status = textos.de(
            (if (consolidado) TextoPdfEspelho.STATUS_CONSOLIDADO else TextoPdfEspelho.STATUS_NAO_CONSOLIDADO).texto()
        )
        val periodo = "${relatorio.dataInicio.format(dateFormatter)} ~ ${
            relatorio.dataFim.format(dateFormatter)
        }"
        canvas.drawText("$periodo $status", 36f, 70f, paints.headerMuted)
        canvas.drawText(textos.de(TextoPdfEspelho.PAGINA.texto(pageNumber)), 760f, 38f, paints.headerMuted)

        if (showResumo) {
            drawSummaryCard(
                canvas,
                paints,
                36f,
                82f,
                174f,
                20f,
                textos.de(TextoPdfEspelho.HORAS_PERIODO.texto()),
                resumoTopo.horasPeriodo
            )
            drawSummaryCard(
                canvas,
                paints,
                218f,
                82f,
                174f,
                20f,
                textos.de(TextoPdfEspelho.HORAS_TRABALHADAS.texto()),
                resumoTopo.horasTrabalhadas
            )
            drawSummaryCard(
                canvas,
                paints,
                400f,
                82f,
                174f,
                20f,
                textos.de(TextoPdfEspelho.AUSENCIAS.texto()),
                resumoTopo.ausencias
            )
            drawSummaryCard(
                canvas,
                paints,
                582f,
                82f,
                188f,
                20f,
                textos.de(TextoPdfEspelho.TOLERANCIAS.texto()),
                resumoTopo.tolerancias
            )

            drawSummaryCard(
                canvas,
                paints,
                36f,
                106f,
                232f,
                20f,
                textos.de(TextoPdfEspelho.BANCO_INICIAL.texto()),
                resumoTopo.bancoInicial
            )
            drawSummaryCard(
                canvas,
                paints,
                278f,
                106f,
                232f,
                20f,
                textos.de(TextoPdfEspelho.SALDO_MES.texto()),
                resumoTopo.saldoMes,
                resumoTopo.saldoMesPositivo
            )
            drawSummaryCard(
                canvas,
                paints,
                520f,
                106f,
                250f,
                20f,
                textos.de(TextoPdfEspelho.BANCO_FINAL.texto()),
                resumoTopo.bancoFinal,
                resumoTopo.bancoFinalPositivo
            )

            if (relatorio.eventosSaldo.isNotEmpty()) {
                drawEventosSaldo(
                    canvas = canvas,
                    paints = paints,
                    eventos = relatorio.eventosSaldo,
                    topY = 136f
                )
            }
        }

        val tableY = if (showResumo) cardBottom + 16f else 88f
        drawTableHeader(canvas, paints, tableY)
        return tableY + 18f
    }

    private fun drawEventosSaldo(
        canvas: Canvas,
        paints: PdfPaints,
        eventos: List<AjusteSaldo>,
        topY: Float
    ) {
        val eventosVisiveis = eventos.take(4)

        canvas.drawText(
            textos.de(TextoPdfEspelho.EVENTOS_SALDO_TITULO.texto()),
            36f,
            topY,
            paints.headerStrong
        )

        var y = topY + 12f

        eventosVisiveis.forEach { evento ->
            val isMarcadorZeramento = evento.tipo.name.startsWith("ZERAR_BANCO")
            val valorPaint =
                if (isMarcadorZeramento) paints.headerMuted else saldoPaint(paints, evento.minutos)
            val valorTexto = if (isMarcadorZeramento) {
                textos.de(TextoPdfEspelho.EVENTO_REINICIO.texto())
            } else {
                evento.minutosFormatadosExtenso
            }
            val tipo = "${evento.tipo.emoji} ${textos.de(evento.tipo.texto())}"
            val justificativa = evento.justificativa
                .replace("\n", " ")
                .trim()
                .take(72)

            canvas.drawText(evento.dataFormatada, 36f, y, paints.headerMuted)
            canvas.drawText(tipo, 92f, y, paints.headerMuted)
            canvas.drawText(valorTexto, 220f, y, valorPaint)
            canvas.drawText(justificativa, 290f, y, paints.headerMuted)

            y += 12f
        }

        if (eventos.size > eventosVisiveis.size) {
            canvas.drawText(
                (eventos.size - eventosVisiveis.size).let { aMais ->
                    // A quantidade escolhe a forma do plural e também entra no texto ("+3 eventos…").
                    textos.de(TextoPdfEspelho.EVENTOS_A_MAIS.plural(aMais, aMais))
                },
                36f,
                y,
                paints.headerMuted
            )
        }
    }

    private fun drawSummaryCard(
        canvas: Canvas,
        paints: PdfPaints,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        label: String,
        value: String,
        isPositive: Boolean? = null
    ) {
        drawRoundedRect(canvas, RectF(x, y, x + w, y + h), 7f, paints.summaryCardBg)
        canvas.drawText(label, x + 7f, y + 8f, paints.summaryLabel)

        val valuePaint = when (isPositive) {
            true -> paints.summaryValuePositive
            false -> paints.summaryValueNegative
            null -> paints.summaryValueNeutral
        }

        canvas.drawText(value, x + 7f, y + 17f, valuePaint)
    }

    private fun drawTableHeader(canvas: Canvas, paints: PdfPaints, y: Float) {
        drawRoundedRect(
            canvas = canvas,
            rect = RectF(22f, y - 14f, PAGE_WIDTH - 22f, y + 7f),
            radius = 8f,
            paint = paints.tableHeaderBg
        )

        canvas.drawText(textos.de(TextoPdfEspelho.COLUNA_DATA.texto()), X_DATA, y, paints.tableHeaderText)
        canvas.drawText(textos.de(TextoPdfEspelho.COLUNA_ENTRADA.texto()), X_ENTRADA, y, paints.tableHeaderText)
        canvas.drawText(textos.de(TextoPdfEspelho.COLUNA_SAIDA.texto()), X_SAIDA, y, paints.tableHeaderText)
        canvas.drawText(textos.de(TextoPdfEspelho.COLUNA_TRABALHADO.texto()), X_TRABALHADO, y, paints.tableHeaderText)
        canvas.drawText(textos.de(TextoPdfEspelho.COLUNA_SALDO.texto()), X_SALDO, y, paints.tableHeaderText)
        canvas.drawText(textos.de(TextoPdfEspelho.COLUNA_BANCO.texto()), X_BANCO, y, paints.tableHeaderText)
    }

    private fun drawDayBlock(
        canvas: Canvas,
        paints: PdfPaints,
        dia: ResumoDiaCompleto,
        bancoDepoisDoDia: Int,
        topY: Float,
        zebra: Boolean
    ): Float {
        val turnos = buildTurnos(dia.pontos)
        val rowHeights = if (turnos.isEmpty()) {
            listOf(24f)
        } else {
            turnos.map { estimateTurnoRowHeight(it) }
        }

        val motivoDia = getMotivoDia(dia)
        val motivoHeight = if (motivoDia.isNullOrBlank()) 0f else 14f
        val abonoHeight = if (!dia.isFuturo && dia.tempoAbonadoMinutos > 0) 10f else 0f
        val resumoHeight = 15f
        val basePadding = 10f
        val totalHeight = rowHeights.sum() + motivoHeight + abonoHeight + resumoHeight + basePadding

        val bg = if (zebra) paints.dayBg else paints.dayBgAlt
        drawRoundedRect(
            canvas = canvas,
            rect = RectF(22f, topY, PAGE_WIDTH - 22f, topY + totalHeight),
            radius = 7f,
            paint = bg
        )

        var currentY = topY + 14f
        val dateText = "${dia.data.format(dateFormatter)} (${
            dia.data.dayOfWeek.getDisplayName(
                TextStyle.SHORT,
                localePtBR
            ).lowercase()
        })"
        canvas.drawText(dateText, X_DATA, currentY, paints.dateText)

        if (!motivoDia.isNullOrBlank()) {
            drawRoundedRect(
                canvas = canvas,
                rect = RectF(X_ENTRADA - 8f, topY + 4f, PAGE_WIDTH - 34f, topY + 19f),
                radius = 6f,
                paint = paints.dayBadgeBg
            )
            canvas.drawText(motivoDia.take(78), X_ENTRADA, currentY, paints.dayBadgeText)
            currentY += motivoHeight
        }

        if (turnos.isEmpty()) {
            canvas.drawText(textos.de(TextoPdfEspelho.SEM_MARCACOES.texto()), X_ENTRADA, currentY, paints.mutedPaint)

            val worked = if (dia.isFuturo) 0 else dia.totalComputadoMinutos
            val saldo = if (dia.isFuturo) 0 else dia.saldoDiaMinutos

            canvas.drawText(
                worked.minutosParaHoraMinuto(),
                X_TRABALHADO,
                currentY,
                paints.bodyStrong
            )
            canvas.drawText(
                saldo.minutosParaSaldoFormatado(),
                X_SALDO,
                currentY,
                saldoPaint(paints, saldo)
            )
            canvas.drawText(
                bancoDepoisDoDia.minutosParaSaldoFormatado(),
                X_BANCO,
                currentY,
                saldoPaint(paints, bancoDepoisDoDia)
            )
            currentY += 18f
        } else {
            turnos.forEachIndexed { index, turno ->
                drawTurnoRow(
                    canvas = canvas,
                    paints = paints,
                    turno = turno,
                    rowY = currentY,
                    saldoDia = if (index == 0) {
                        if (dia.isFuturo) 0 else dia.saldoDiaMinutos
                    } else null,
                    bancoDepoisDoDia = if (index == 0) bancoDepoisDoDia else null,
                    isFuturo = dia.isFuturo
                )

                currentY += rowHeights[index]
                if (index < turnos.lastIndex) {
                    canvas.drawLine(
                        X_ENTRADA - 10f,
                        currentY - 5f,
                        PAGE_WIDTH - 34f,
                        currentY - 5f,
                        paints.rowLine
                    )
                }
            }
        }

        if (!dia.isFuturo && dia.tempoAbonadoMinutos > 0) {
            canvas.drawText(
                textos.de(TextoPdfEspelho.ABONO.texto(dia.tempoAbonadoMinutos.minutosParaHoraMinuto())),
                X_TRABALHADO,
                currentY,
                paints.abonoText
            )
            currentY += abonoHeight
        }

        val resumoTrabalhado = if (dia.isFuturo) 0 else dia.totalComputadoMinutos
        val resumoSaldo = if (dia.isFuturo) 0 else dia.saldoDiaMinutos

        canvas.drawLine(34f, currentY - 3f, PAGE_WIDTH - 34f, currentY - 3f, paints.separator)
        canvas.drawText(textos.de(TextoPdfEspelho.RESUMO.texto()), X_DATA, currentY + 7f, paints.summaryRowLabel)
        canvas.drawText(
            resumoTrabalhado.minutosParaHoraMinuto(),
            X_TRABALHADO,
            currentY + 7f,
            paints.summaryRowValue
        )
        canvas.drawText(
            resumoSaldo.minutosParaSaldoFormatado(),
            X_SALDO,
            currentY + 7f,
            saldoPaint(paints, resumoSaldo)
        )
        canvas.drawText(
            bancoDepoisDoDia.minutosParaSaldoFormatado(),
            X_BANCO,
            currentY + 7f,
            saldoPaint(paints, bancoDepoisDoDia)
        )

        return totalHeight + 5f
    }

    private fun drawTurnoRow(
        canvas: Canvas,
        paints: PdfPaints,
        turno: TurnoPdf,
        rowY: Float,
        saldoDia: Int?,
        bancoDepoisDoDia: Int?,
        isFuturo: Boolean
    ) {
        drawPointCell(canvas, paints, turno.entrada, X_ENTRADA, rowY)
        drawPointCell(canvas, paints, turno.saida, X_SAIDA, rowY)

        val duracaoConsiderada = if (isFuturo) 0 else turno.duracaoConsideradaMinutos()
        val toleranciaTurno = if (isFuturo) 0 else turno.toleranciaMinutos()

        canvas.drawText(
            duracaoConsiderada.minutosParaHoraMinuto(),
            X_TRABALHADO,
            rowY,
            paints.bodyStrong
        )

        if (toleranciaTurno != 0) {
            val sinal = if (toleranciaTurno > 0) "+" else "-"
            val texto = textos.de(
                TextoPdfEspelho.TOLERANCIA_TURNO.texto(sinal, formatarMinutosCompacto(abs(toleranciaTurno)))
            )
            canvas.drawText(texto, X_TRABALHADO, rowY + 8f, paints.toleranceText)
        }

        if (saldoDia != null) {
            canvas.drawText(
                saldoDia.minutosParaSaldoFormatado(),
                X_SALDO,
                rowY,
                saldoPaint(paints, saldoDia)
            )
        }

        if (bancoDepoisDoDia != null) {
            canvas.drawText(
                bancoDepoisDoDia.minutosParaSaldoFormatado(),
                X_BANCO,
                rowY,
                saldoPaint(paints, bancoDepoisDoDia)
            )
        }
    }

    private fun drawPointCell(
        canvas: Canvas,
        paints: PdfPaints,
        ponto: Ponto?,
        x: Float,
        y: Float
    ) {
        if (ponto == null) {
            canvas.drawText("-", x, y, paints.mutedPaint)
            return
        }

        var currentX = x

        if (ponto.temFotoComprovante) {
            drawCameraIcon(canvas, currentX, y - 7f, paints.iconCamera)
            currentX += 12f
        }

        if (ponto.temLocalizacao) {
            drawLocationIcon(canvas, currentX, y - 7f, paints.iconLocation)
            currentX += 11f
        }

        val real = ponto.hora.format(timeFormatter)
        val considerada = ponto.horaConsiderada.format(timeFormatter)

        val larguraHora = if (ponto.temAjusteTolerancia) {
            val realWidth =
                drawStrikethroughText(canvas, real, currentX, y, paints.pointTimeRealAdjusted)
            val arrowText = " ➛ $considerada"
            canvas.drawText(arrowText, currentX + realWidth + 2f, y, paints.pointTimeConsidered)
            realWidth + 2f + paints.pointTimeConsidered.measureText(arrowText)
        } else {
            canvas.drawText(real, currentX, y, paints.pointTime)
            paints.pointTime.measureText(real)
        }

        if (ponto.horaAutoFilled) {
            drawSparkleIcon(
                canvas = canvas,
                cx = currentX + larguraHora + 7f,
                cy = y - 5f,
                size = 4.4f,
                paint = paints.iconSparkle
            )
        }

        val nsrText = ponto.nsr?.takeIf { it.isNotBlank() }?.let { "# $it" } ?: "# -"
        canvas.drawText(nsrText, x + 13f, y + 8f, paints.nsrText)

        if (ponto.nsrAutoFilled) {
            drawSparkleIcon(
                canvas = canvas,
                cx = x + 13f + paints.nsrText.measureText(nsrText) + 7f,
                cy = y + 3.5f,
                size = 3.8f,
                paint = paints.iconSparkle
            )
        }

        var commentY = y + 16f
        comentariosDoPonto(ponto).take(2).forEach { comentario ->
            canvas.drawText(comentario.take(36), x + 13f, commentY, paints.commentText)
            commentY += 7.5f
        }
    }

    private fun drawStrikethroughText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        paint: Paint
    ): Float {
        canvas.drawText(text, x, y, paint)
        val width = paint.measureText(text)
        canvas.drawLine(x, y - 3f, x + width, y - 3f, paint)
        return width
    }

    private fun estimateDayHeight(dia: ResumoDiaCompleto): Float {
        val turnos = buildTurnos(dia.pontos)
        val rowHeights = if (turnos.isEmpty()) {
            listOf(24f)
        } else {
            turnos.map { estimateTurnoRowHeight(it) }
        }

        val motivoHeight = if (getMotivoDia(dia).isNullOrBlank()) 0f else 14f
        val abonoHeight = if (!dia.isFuturo && dia.tempoAbonadoMinutos > 0) 10f else 0f
        val resumoHeight = 15f
        val basePadding = 10f

        return rowHeights.sum() + motivoHeight + abonoHeight + resumoHeight + basePadding + 5f
    }

    private fun estimateTurnoRowHeight(turno: TurnoPdf): Float {
        val maxComments = max(
            comentariosDoPonto(turno.entrada).size,
            comentariosDoPonto(turno.saida).size
        ).coerceAtMost(2)

        return max(22f, 17f + maxComments * 7.5f)
    }

    private fun buildTurnos(pontos: List<Ponto>): List<TurnoPdf> =
        pontos.chunked(2).mapIndexed { index, chunk ->
            TurnoPdf(
                index = index + 1,
                entrada = chunk.getOrNull(0),
                saida = chunk.getOrNull(1)
            )
        }

    private fun getMotivoDia(dia: ResumoDiaCompleto): String? = motivoDiaEspelho(dia, textos)

    private fun calcularResumoTopo(relatorio: GerarRelatorioMensalUseCase.RelatorioMensal): ResumoTopo {
        val bancoFinal = relatorio.saldoInicialBancoMinutos +
                relatorio.dias
                    .filterNot { it.isFuturo }
                    .sumOf { it.saldoDiaMinutos }

        val tolerancias = relatorio.dias
            .filterNot { it.isFuturo }
            .sumOf { dia ->
                buildTurnos(dia.pontos).sumOf { it.toleranciaMinutos().coerceAtLeast(0) }
            }

        val ausencias = relatorio.totalAbonadoMinutos

        return ResumoTopo(
            horasPeriodo = relatorio.totalEsperadoFormatado,
            horasTrabalhadas = relatorio.totalTrabalhadoFormatado,
            ausencias = ausencias.minutosParaHoraMinuto(),
            tolerancias = tolerancias.minutosParaHoraMinuto(),
            bancoInicial = relatorio.saldoInicialBancoMinutos.minutosParaSaldoFormatado(),
            saldoMes = relatorio.saldoFormatado,
            saldoMesPositivo = relatorio.saldoMinutos >= 0,
            bancoFinal = bancoFinal.minutosParaSaldoFormatado(),
            bancoFinalPositivo = bancoFinal >= 0
        )
    }

    private fun comentariosDoPonto(ponto: Ponto?): List<String> {
        if (ponto == null) return emptyList()

        return listOfNotNull(
            ponto.observacao?.trim()?.takeIf { it.isNotBlank() },
            ponto.justificativaInconsistencia?.trim()?.takeIf { it.isNotBlank() }
        ).distinct()
    }

    private fun formatarMinutosCompacto(minutos: Int): String {
        val horas = minutos / 60
        val mins = minutos % 60
        return if (horas > 0) {
            "${horas}h ${mins.toString().padStart(2, '0')}min"
        } else {
            "${mins}min"
        }
    }

    private fun saldoPaint(paints: PdfPaints, valor: Int): Paint =
        if (valor < 0) paints.negativeValue else paints.positiveValue

    private data class TurnoPdf(
        val index: Int,
        val entrada: Ponto?,
        val saida: Ponto?
    ) {
        fun duracaoConsideradaMinutos(): Int {
            val inicio = entrada?.horaConsiderada ?: return 0
            val fim = saida?.horaConsiderada ?: return 0
            return durationMinutes(inicio, fim)
        }

        fun duracaoRealMinutos(): Int {
            val inicio = entrada?.hora ?: return 0
            val fim = saida?.hora ?: return 0
            return durationMinutes(inicio, fim)
        }

        fun toleranciaMinutos(): Int =
            duracaoConsideradaMinutos() - duracaoRealMinutos()

        private fun durationMinutes(inicio: LocalTime, fim: LocalTime): Int {
            var minutes = Duration.between(inicio, fim).toMinutes().toInt()
            if (minutes < 0) minutes += 24 * 60
            return minutes.coerceAtLeast(0)
        }
    }

    private data class ResumoTopo(
        val horasPeriodo: String,
        val horasTrabalhadas: String,
        val ausencias: String,
        val tolerancias: String,
        val bancoInicial: String,
        val saldoMes: String,
        val saldoMesPositivo: Boolean,
        val bancoFinal: String,
        val bancoFinalPositivo: Boolean
    )

    private fun drawSparkleIcon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        paint: Paint
    ) {
        canvas.drawLine(cx, cy - size, cx, cy + size, paint)
        canvas.drawLine(cx - size, cy, cx + size, cy, paint)
        canvas.drawLine(
            cx - size * 0.65f,
            cy - size * 0.65f,
            cx + size * 0.65f,
            cy + size * 0.65f,
            paint
        )
        canvas.drawLine(
            cx - size * 0.65f,
            cy + size * 0.65f,
            cx + size * 0.65f,
            cy - size * 0.65f,
            paint
        )
    }

    private fun drawCameraIcon(canvas: Canvas, x: Float, y: Float, paint: Paint) {
        canvas.drawRoundRect(RectF(x, y, x + 8f, y + 6f), 1.8f, 1.8f, paint)
        canvas.drawRect(x + 1.8f, y - 1.6f, x + 4.6f, y, paint)
        canvas.drawCircle(
            x + 4f,
            y + 3f,
            1.45f,
            Paint(paint).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 0.7f
            }
        )
    }

    private fun drawLocationIcon(canvas: Canvas, x: Float, y: Float, paint: Paint) {
        val path = Path()
        path.moveTo(x + 3.6f, y + 7f)
        path.cubicTo(x - 1.6f, y + 0.8f, x, y - 4.4f, x + 3.6f, y - 4.4f)
        path.cubicTo(x + 7.2f, y - 4.4f, x + 9f, y + 0.8f, x + 3.6f, y + 7f)
        path.close()
        canvas.drawPath(path, paint)
        canvas.drawCircle(x + 3.6f, y - 1f, 1.2f, Paint(paint).apply { color = Color.WHITE })
    }

    private fun drawRoundedRect(canvas: Canvas, rect: RectF, radius: Float, paint: Paint) {
        canvas.drawRoundRect(rect, radius, radius, paint)
    }

    private class PdfPaints {
        private val colorPrimary = Color.parseColor("#1565C0")
        private val colorPrimaryDark = Color.parseColor("#0D47A1")
        private val colorPrimarySoft = Color.parseColor("#E3F2FD")
        private val colorCard = Color.WHITE
        private val colorCardAlt = Color.parseColor("#F8FAFC")
        private val colorBorder = Color.parseColor("#D7E3F4")
        private val colorText = Color.parseColor("#0F172A")
        private val colorMuted = Color.parseColor("#64748B")
        private val colorPositive = Color.parseColor("#0F9D58")
        private val colorNegative = Color.parseColor("#D93025")
        private val colorWarning = Color.parseColor("#F59E0B")
        private val colorPurple = Color.parseColor("#7C3AED")

        val headerCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorCard }

        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 12.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerStrong = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 7.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val summaryCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimarySoft }

        val summaryLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 5.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val summaryValueNeutral = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 7.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val summaryValuePositive = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPositive
            textSize = 7.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val summaryValueNegative = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorNegative
            textSize = 7.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimary }

        val tableHeaderText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val dayBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorCard }
        val dayBgAlt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorCardAlt }

        val dateText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 6.9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val dayBadgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimarySoft }

        val dayBadgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 6.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val pointTime = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 7.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val pointTimeRealAdjusted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 7.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val pointTimeConsidered = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 7.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val nsrText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 5.9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val commentText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 5.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }

        val bodyStrong = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 6.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val toleranceText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPurple
            textSize = 5.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val abonoText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPurple
            textSize = 6.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 6.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }

        val summaryRowLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 6.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val summaryRowValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 6.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val positiveValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPositive
            textSize = 6.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val negativeValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorNegative
            textSize = 6.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val rowLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EDF2F7")
            strokeWidth = 0.6f
        }

        val separator = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorBorder
            strokeWidth = 0.8f
        }

        val iconCamera = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimary
            style = Paint.Style.FILL
        }

        val iconLocation = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPurple
            style = Paint.Style.FILL
        }

        val iconSparkle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorWarning
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
    }

    private companion object {
        const val PAGE_WIDTH = 842f
        const val PAGE_HEIGHT = 595f
        const val PAGE_BOTTOM_MARGIN = 22f

        const val X_DATA = 36f
        const val X_ENTRADA = 140f
        const val X_SAIDA = 308f
        const val X_TRABALHADO = 486f
        const val X_SALDO = 592f
        const val X_BANCO = 700f
    }
}

/**
 * Texto do selo de motivo do dia no espelho de ponto. Função pura para ser testável na JVM.
 *
 * Dia útil passado sem ponto e sem ausência mostra "Sem registro" (saldo 0h, não é débito).
 * A ordem do `when` define a precedência: dia futuro, férias, ausências, feriado e folga vencem
 * "Sem registro", mesmo quando `isDiaUtil` é verdadeiro (ex.: folga por `isDescanso` com carga prevista).
 */
internal fun motivoDiaEspelho(dia: ResumoDiaCompleto, textos: Textos): String? {
    if (dia.isFuturo) return textos.de(TextoPdfEspelho.MOTIVO_DIA_FUTURO.texto())

    return when {
        dia.isFerias -> textos.de(TextoPdfEspelho.MOTIVO_FERIAS.texto())
        dia.isAtestado -> textos.de(TextoPdfEspelho.MOTIVO_ATESTADO.texto())
        dia.isDayOff -> textos.de(TextoPdfEspelho.MOTIVO_DAY_OFF.texto())
        dia.isFaltaJustificada -> textos.de(TextoPdfEspelho.MOTIVO_FALTA_JUSTIFICADA.texto())
        dia.isFaltaInjustificada -> textos.de(TextoPdfEspelho.MOTIVO_FALTA_INJUSTIFICADA.texto())
        dia.temFeriado -> dia.feriadosDoDia.joinToString(" | ") { feriado ->
            textos.de(TextoPdfEspelho.MOTIVO_FERIADO.texto(feriado.nome))
        }
        dia.isDescanso || dia.cargaHorariaEfetivaMinutos == 0 ->
            textos.de(TextoPdfEspelho.MOTIVO_FOLGA_SEMANAL.texto())
        dia.isSemRegistroPassadoEmDiaUtil -> textos.de(TextoRelatorio.SEM_REGISTRO.texto())
        else -> dia.descricaoDiaEspecial?.resolver(textos)
    }
}
