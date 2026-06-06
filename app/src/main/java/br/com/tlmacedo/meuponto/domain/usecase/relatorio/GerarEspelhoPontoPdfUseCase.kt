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
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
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
 * Regras importantes:
 * 1. Não usa reflexão para identificar OCR, foto, localização ou comentário.
 * 2. Usa os mesmos campos reais da tela do ponto do dia:
 *    - ponto.horaAutoFilled
 *    - ponto.nsrAutoFilled
 *    - ponto.temFotoComprovante
 *    - ponto.temLocalizacao
 *    - ponto.observacao
 *    - ponto.justificativaInconsistencia
 * 3. Dias futuros aparecem como DIA FUTURO e não movimentam horas, saldo do dia nem banco.
 * 4. O PDF apenas apresenta o resultado vindo do domínio, sem recalcular saldo do período.
 */
class GerarEspelhoPontoPdfUseCase @Inject constructor(
    @ApplicationContext private val context: Context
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
                consolidado = consolidado
            )

            var bancoAcumulado = relatorio.saldoInicialBancoMinutos

            relatorio.dias.forEachIndexed { index, dia ->
                val saldoDiaParaBanco = if (dia.isFuturo) 0 else dia.saldoDiaMinutos
                val bancoDepoisDoDia = bancoAcumulado + saldoDiaParaBanco
                val dayHeight = estimateDayHeight(dia)

                if (y + dayHeight > PAGE_HEIGHT - 28f) {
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
                        consolidado = consolidado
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
        consolidado: Boolean
    ): Float {
        drawRoundedRect(
            canvas = canvas,
            rect = RectF(22f, 18f, PAGE_WIDTH - 22f, 142f),
            radius = 14f,
            paint = paints.headerCardBg
        )

        canvas.drawText(
            relatorio.tituloRelatorio.uppercase(),
            36f,
            38f,
            paints.title
        )

        canvas.drawText(
            "Empresa: ${emprego.nome}",
            36f,
            58f,
            paints.headerStrong
        )

        val status = if (consolidado) "[consolidado]" else "[não consolidado]"
        val periodo = "${relatorio.dataInicio.format(dateFormatter)} ~ ${
            relatorio.dataFim.format(dateFormatter)
        }"
        canvas.drawText("$periodo $status", 36f, 76f, paints.headerMuted)
        canvas.drawText("Página $pageNumber", 734f, 38f, paints.headerMuted)

        drawSummaryCard(
            canvas,
            paints,
            36f,
            88f,
            176f,
            22f,
            "Horas para o período",
            resumoTopo.horasPeriodo
        )
        drawSummaryCard(
            canvas,
            paints,
            222f,
            88f,
            176f,
            22f,
            "Horas trabalhadas",
            resumoTopo.horasTrabalhadas
        )
        drawSummaryCard(canvas, paints, 408f, 88f, 176f, 22f, "Ausências", resumoTopo.ausencias)
        drawSummaryCard(canvas, paints, 594f, 88f, 176f, 22f, "Tolerâncias", resumoTopo.tolerancias)

        drawSummaryCard(
            canvas,
            paints,
            36f,
            114f,
            232f,
            22f,
            "Banco horas inicial",
            resumoTopo.bancoInicial
        )
        drawSummaryCard(
            canvas,
            paints,
            278f,
            114f,
            232f,
            22f,
            "Saldo do mês",
            resumoTopo.saldoMes,
            resumoTopo.saldoMesPositivo
        )
        drawSummaryCard(
            canvas,
            paints,
            520f,
            114f,
            250f,
            22f,
            "Banco horas final",
            resumoTopo.bancoFinal,
            resumoTopo.bancoFinalPositivo
        )

        drawTableHeader(canvas, paints, 160f)
        return 182f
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
        drawRoundedRect(canvas, RectF(x, y, x + w, y + h), 8f, paints.summaryCardBg)
        canvas.drawText(label, x + 8f, y + 9f, paints.summaryLabel)

        val valuePaint = when (isPositive) {
            true -> paints.summaryValuePositive
            false -> paints.summaryValueNegative
            null -> paints.summaryValueNeutral
        }

        canvas.drawText(value, x + 8f, y + 18f, valuePaint)
    }

    private fun drawTableHeader(canvas: Canvas, paints: PdfPaints, y: Float) {
        drawRoundedRect(
            canvas = canvas,
            rect = RectF(22f, y - 16f, PAGE_WIDTH - 22f, y + 8f),
            radius = 10f,
            paint = paints.tableHeaderBg
        )

        canvas.drawText("Data", X_DATA, y, paints.tableHeaderText)
        canvas.drawText("Entrada", X_ENTRADA, y, paints.tableHeaderText)
        canvas.drawText("Saída", X_SAIDA, y, paints.tableHeaderText)
        canvas.drawText("Trab. no dia", X_TRABALHADO, y, paints.tableHeaderText)
        canvas.drawText("Saldo do dia", X_SALDO, y, paints.tableHeaderText)
        canvas.drawText("Banco Horas", X_BANCO, y, paints.tableHeaderText)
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
            listOf(36f)
        } else {
            turnos.map { estimateTurnoRowHeight(it) }
        }

        val motivoDia = getMotivoDia(dia)
        val motivoHeight = if (motivoDia.isNullOrBlank()) 0f else 18f
        val abonoHeight = if (!dia.isFuturo && dia.tempoAbonadoMinutos > 0) 12f else 0f
        val resumoHeight = 18f
        val basePadding = 16f
        val totalHeight = rowHeights.sum() + motivoHeight + abonoHeight + resumoHeight + basePadding

        val bg = if (zebra) paints.dayBg else paints.dayBgAlt
        drawRoundedRect(
            canvas = canvas,
            rect = RectF(22f, topY, PAGE_WIDTH - 22f, topY + totalHeight),
            radius = 10f,
            paint = bg
        )

        var currentY = topY + 18f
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
                rect = RectF(X_ENTRADA - 8f, topY + 6f, PAGE_WIDTH - 34f, topY + 24f),
                radius = 7f,
                paint = paints.dayBadgeBg
            )
            canvas.drawText(motivoDia.take(70), X_ENTRADA, currentY, paints.dayBadgeText)
            currentY += motivoHeight
        }

        if (turnos.isEmpty()) {
            canvas.drawText("Sem marcações", X_ENTRADA, currentY, paints.mutedPaint)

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
                saldoY(currentY),
                saldoPaint(paints, saldo)
            )
            canvas.drawText(
                bancoDepoisDoDia.minutosParaSaldoFormatado(),
                X_BANCO,
                saldoY(currentY),
                saldoPaint(paints, bancoDepoisDoDia)
            )
            currentY += 24f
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
                canvas.drawLine(
                    X_ENTRADA - 10f,
                    currentY - 6f,
                    PAGE_WIDTH - 34f,
                    currentY - 6f,
                    paints.rowLine
                )
            }
        }

        if (!dia.isFuturo && dia.tempoAbonadoMinutos > 0) {
            canvas.drawText(
                "(abono) ${dia.tempoAbonadoMinutos.minutosParaHoraMinuto()}",
                X_TRABALHADO,
                currentY,
                paints.abonoText
            )
            currentY += abonoHeight
        }

        val resumoTrabalhado = if (dia.isFuturo) 0 else dia.totalComputadoMinutos
        val resumoSaldo = if (dia.isFuturo) 0 else dia.saldoDiaMinutos

        canvas.drawLine(34f, currentY - 4f, PAGE_WIDTH - 34f, currentY - 4f, paints.separator)
        canvas.drawText("Resumo", X_DATA, currentY + 8f, paints.summaryRowLabel)
        canvas.drawText(
            resumoTrabalhado.minutosParaHoraMinuto(),
            X_TRABALHADO,
            currentY + 8f,
            paints.summaryRowValue
        )
        canvas.drawText(
            resumoSaldo.minutosParaSaldoFormatado(),
            X_SALDO,
            currentY + 8f,
            saldoPaint(paints, resumoSaldo)
        )
        canvas.drawText(
            bancoDepoisDoDia.minutosParaSaldoFormatado(),
            X_BANCO,
            currentY + 8f,
            saldoPaint(paints, bancoDepoisDoDia)
        )

        return totalHeight + 8f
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
            val texto = "($sinal${formatarMinutosCompacto(abs(toleranciaTurno))} toler.)"
            canvas.drawText(texto, X_TRABALHADO, rowY + 10f, paints.toleranceText)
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
            currentX += 13f
        }

        if (ponto.temLocalizacao) {
            drawLocationIcon(canvas, currentX, y - 7f, paints.iconLocation)
            currentX += 12f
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
                cx = currentX + larguraHora + 8f,
                cy = y - 5f,
                size = 5f,
                paint = paints.iconSparkle
            )
        }

        val nsrText = ponto.nsr?.takeIf { it.isNotBlank() }?.let { "# $it" } ?: "# -"
        canvas.drawText(nsrText, x + 14f, y + 10f, paints.nsrText)

        if (ponto.nsrAutoFilled) {
            drawSparkleIcon(
                canvas = canvas,
                cx = x + 14f + paints.nsrText.measureText(nsrText) + 8f,
                cy = y + 5f,
                size = 4.3f,
                paint = paints.iconSparkle
            )
        }

        var commentY = y + 20f
        comentariosDoPonto(ponto).take(3).forEach { comentario ->
            canvas.drawText(comentario.take(34), x + 14f, commentY, paints.commentText)
            commentY += 9f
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
            listOf(36f)
        } else {
            turnos.map { estimateTurnoRowHeight(it) }
        }

        val motivoHeight = if (getMotivoDia(dia).isNullOrBlank()) 0f else 18f
        val abonoHeight = if (!dia.isFuturo && dia.tempoAbonadoMinutos > 0) 12f else 0f
        val resumoHeight = 18f
        val basePadding = 16f

        return rowHeights.sum() + motivoHeight + abonoHeight + resumoHeight + basePadding + 8f
    }

    private fun estimateTurnoRowHeight(turno: TurnoPdf): Float {
        val maxComments = max(
            comentariosDoPonto(turno.entrada).size,
            comentariosDoPonto(turno.saida).size
        )
        return max(32f, 22f + maxComments * 9f)
    }

    private fun buildTurnos(pontos: List<Ponto>): List<TurnoPdf> =
        pontos.chunked(2).mapIndexed { index, chunk ->
            TurnoPdf(
                index = index + 1,
                entrada = chunk.getOrNull(0),
                saida = chunk.getOrNull(1)
            )
        }

    private fun getMotivoDia(dia: ResumoDiaCompleto): String? {
        if (dia.isFuturo) return "DIA FUTURO"

        return when {
            dia.isFerias -> "FÉRIAS"
            dia.isAtestado -> "ATESTADO"
            dia.isDayOff -> "DAY OFF"
            dia.isFaltaJustificada -> "FALTA JUSTIFICADA"
            dia.isFaltaInjustificada -> "FALTA INJUSTIFICADA"
            dia.temFeriado -> dia.feriadosDoDia.joinToString(" | ") { feriado ->
                "FERIADO ${feriado.nome}"
            }

            dia.isDescanso || dia.cargaHorariaEfetivaMinutos == 0 -> "FOLGA SEMANAL"
            else -> dia.descricaoDiaEspecial
        }
    }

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

    private fun saldoY(y: Float): Float = y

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
        canvas.drawRoundRect(RectF(x, y, x + 9f, y + 7f), 2f, 2f, paint)
        canvas.drawRect(x + 2f, y - 2f, x + 5f, y, paint)
        canvas.drawCircle(
            x + 4.5f,
            y + 3.5f,
            1.7f,
            Paint(paint).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
        )
    }

    private fun drawLocationIcon(canvas: Canvas, x: Float, y: Float, paint: Paint) {
        val path = Path()
        path.moveTo(x + 4f, y + 8f)
        path.cubicTo(x - 2f, y + 1f, x, y - 5f, x + 4f, y - 5f)
        path.cubicTo(x + 8f, y - 5f, x + 10f, y + 1f, x + 4f, y + 8f)
        path.close()
        canvas.drawPath(path, paint)
        canvas.drawCircle(x + 4f, y - 1f, 1.4f, Paint(paint).apply { color = Color.WHITE })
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
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerStrong = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 8.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val summaryCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimarySoft }
        val summaryLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 6.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val summaryValueNeutral = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val summaryValuePositive = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPositive
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val summaryValueNegative = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorNegative
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimary }
        val tableHeaderText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val dayBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorCard }
        val dayBgAlt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorCardAlt }
        val dateText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 7.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dayBadgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimarySoft }
        val dayBadgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val pointTime = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 7.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pointTimeRealAdjusted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 7.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pointTimeConsidered = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 7.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val nsrText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 6.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val commentText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 6.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }

        val bodyStrong = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 7.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val toleranceText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPurple
            textSize = 6.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val abonoText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPurple
            textSize = 7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 6.9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }

        val summaryRowLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimaryDark
            textSize = 7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val summaryRowValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorText
            textSize = 7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val positiveValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPositive
            textSize = 7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val negativeValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorNegative
            textSize = 7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val rowLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EDF2F7")
            strokeWidth = 0.8f
        }
        val separator = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorBorder
            strokeWidth = 1f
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
            strokeWidth = 1.2f
        }
    }

    private companion object {
        const val PAGE_WIDTH = 842f
        const val PAGE_HEIGHT = 595f

        const val X_DATA = 36f
        const val X_ENTRADA = 140f
        const val X_SAIDA = 308f
        const val X_TRABALHADO = 486f
        const val X_SALDO = 592f
        const val X_BANCO = 700f
    }
}
