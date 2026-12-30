package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.util.ReflectionHelpers
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * Roda o gerador do espelho inteiro com o resolvedor real (pt-BR) e anota cada texto que ele desenha na página
 * (C-88). Confere, no ponto de chamada, que os textos fixos do PDF continuam os de antes da migração, com os
 * argumentos certos. O `PdfDocument` é simulado (o Robolectric não cria o documento nativo): o arquivo PDF,
 * as coordenadas e as fontes não são conferidos aqui.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR", shadows = [PdfDocumentSimulado::class])
class GerarEspelhoPontoPdfTextosTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Cada texto entregue a `Canvas.drawText`, na ordem do desenho. */
    private val desenhados = mutableListOf<String>()

    @Before
    fun simularDocumento() {
        val canvas = mockk<Canvas>(relaxed = true)
        every { canvas.drawText(capture(desenhados), any<Float>(), any<Float>(), any<Paint>()) } just runs
        PdfDocumentSimulado.canvas = canvas
    }

    // Segunda-feira passada e fixa.
    private val segunda = LocalDate.of(2026, 8, 3)

    private fun dia(data: LocalDate, pontos: List<Ponto> = emptyList(), feriado: Feriado? = null) = ResumoDiaCompleto(
        data = data,
        resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480),
        pontos = pontos,
        feriado = feriado,
        horarioDiaSemana = HorarioDiaSemana(
            empregoId = 1L,
            diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek),
            cargaHorariaMinutos = 480
        )
    )

    private fun ponto(hora: LocalTime, considerada: LocalTime) = Ponto(
        empregoId = 1L,
        dataHora = LocalDateTime.of(segunda, hora),
        horaConsiderada = considerada
    )

    private fun evento(dia: Int, tipo: TipoAjusteSaldo = TipoAjusteSaldo.MANUAL) = AjusteSaldo(
        empregoId = 1L,
        data = LocalDate.of(2026, 8, dia),
        minutos = 30,
        tipo = tipo,
        justificativa = "Acerto"
    )

    private fun relatorio(dias: List<ResumoDiaCompleto>, eventos: List<AjusteSaldo>) =
        GerarRelatorioMensalUseCase.RelatorioMensal(
            empregoId = 1L,
            mesRef = YearMonth.of(2026, 8),
            dataInicio = LocalDate.of(2026, 8, 1),
            dataFim = LocalDate.of(2026, 8, 31),
            dias = dias,
            totalTrabalhadoMinutos = 240,
            totalEsperadoMinutos = 480,
            totalAbonadoMinutos = 0,
            saldoMinutos = -240,
            diasTrabalhados = 1,
            diasUteis = 2,
            eventosSaldo = eventos
        )

    private fun gerar(dias: List<ResumoDiaCompleto>, eventos: List<AjusteSaldo>): List<String> {
        desenhados.clear()
        val resultado = GerarEspelhoPontoPdfUseCase(context, resolvedorDeTeste(context))
            .execute(relatorio(dias, eventos), Emprego(nome = "Padaria São João"), ByteArrayOutputStream())
        assertThat(resultado.exceptionOrNull()).isNull()
        return desenhados.toList()
    }

    @Test
    fun `espelho com eventos, turno com tolerancia, dia sem marcacao e feriado pede os textos de antes`() {
        val frases = gerar(
            dias = listOf(
                // Entrada às 08:03 considerada 08:00: 3 minutos de tolerância a favor.
                dia(
                    segunda,
                    pontos = listOf(
                        ponto(LocalTime.of(8, 3), LocalTime.of(8, 0)),
                        ponto(LocalTime.of(12, 0), LocalTime.of(12, 0))
                    )
                ),
                dia(segunda.plusDays(1)),
                dia(segunda.plusDays(2), feriado = Feriado(nome = "Dia de Teste", tipo = TipoFeriado.NACIONAL))
            ),
            eventos = listOf(evento(1, TipoAjusteSaldo.ZERAR_BANCO), evento(2), evento(3), evento(4), evento(5), evento(6))
        )

        assertThat(frases).containsAtLeast(
            // Título padrão do relatório (chave de TextoRelatorio), resolvido e posto em maiúsculas.
            "ESPELHO DE PONTO",
            "Empresa: Padaria São João",
            "01/08/2026 ~ 31/08/2026 [consolidado]",
            "Pág. 1",
            "Horas para o período",
            "Horas trabalhadas",
            "Ausências",
            "Tolerâncias",
            "Banco horas inicial",
            "Saldo do mês",
            "Banco horas final",
            "Eventos de saldo do banco de horas",
            "Reinício",
            "✏️ Ajuste Manual",
            "+2 eventos de saldo no período",
            "Data",
            "Entrada",
            "Saída",
            "Trab. no dia",
            "Saldo do dia",
            "Banco Horas",
            "(+3min toler.)",
            "Sem marcações",
            "FERIADO Dia de Teste",
            "Resumo"
        )
    }

    @Test
    fun `um evento a mais sai no singular e dia futuro deixa o espelho nao consolidado`() {
        val frases = gerar(
            dias = listOf(dia(LocalDate.now().plusDays(3))),
            eventos = (1..5).map { evento(it) }
        )

        assertThat(frases).containsAtLeast(
            "01/08/2026 ~ 31/08/2026 [não consolidado]",
            "+1 evento de saldo no período",
            "DIA FUTURO"
        )
    }
}

/**
 * Sombra do `PdfDocument` para o Robolectric, que não cria o documento nativo (`startPage` falharia com
 * "document is closed!"): entrega uma página com o `Canvas` do teste e não grava nada.
 */
@Implements(PdfDocument::class)
class PdfDocumentSimulado {
    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page =
        // `Page` é final e de construtor privado: criada por reflexão, com o `Canvas` do teste.
        ReflectionHelpers.callConstructor(
            PdfDocument.Page::class.java,
            ReflectionHelpers.ClassParameter.from(Canvas::class.java, canvas),
            ReflectionHelpers.ClassParameter.from(PdfDocument.PageInfo::class.java, pageInfo)
        )

    @Implementation
    fun finishPage(@Suppress("UNUSED_PARAMETER") page: PdfDocument.Page) = Unit

    @Implementation
    fun writeTo(@Suppress("UNUSED_PARAMETER") out: OutputStream) = Unit

    @Implementation
    fun close() = Unit

    companion object {
        lateinit var canvas: Canvas
    }
}
