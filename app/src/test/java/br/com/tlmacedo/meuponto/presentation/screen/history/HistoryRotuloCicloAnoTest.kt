package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

/** Rótulo do ciclo com ano de 2 dígitos (cartão, folha, filtros, CSV), Mês de RH inalterado e guard de navegação. */
class HistoryRotuloCicloAnoTest {

    private val ciclo = PeriodoHistorico(LocalDate.of(2026, 8, 11), LocalDate.of(2027, 2, 10), DIA_FECHAMENTO_CICLO)
    private val mesRh = PeriodoHistorico(LocalDate.of(2026, 10, 11), LocalDate.of(2026, 11, 10), 11)

    private val versaoSemestral = VersaoJornada(
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        diaInicioFechamentoRH = 11,
        bancoHorasHabilitado = true,
        periodoBancoMeses = 6,
        dataInicioCicloBancoAtual = LocalDate.of(2026, 8, 11)
    )

    private fun estadoCiclo(ciclo: Boolean) = HistoryUiState(
        diaInicioFechamento = 11,
        diaVisivel = LocalDate.of(2026, 10, 25),
        resumoPorCiclo = ciclo,
        bancoHorasHabilitado = true,
        versaoCiclo = versaoSemestral
    )

    @Test
    fun `intervalo do ciclo sai com ano de 2 digitos`() {
        assertEquals("11/08/26 a 10/02/27", ciclo.rotuloIntervaloCiclo(recursosHistorico))
        assertEquals("11/08/26 a 10/02/27", ciclo.rotuloIntervalo(recursosHistorico))
    }

    @Test
    fun `cartao e folha de detalhes no modo Ciclo mostram o ano`() {
        val estado = estadoCiclo(ciclo = true)

        assertEquals("11/08/26 a 10/02/27", estado.rotulosDoResumo(recursosHistorico).intervalo)
        assertEquals("Ciclo do banco · 11/08/26 a 10/02/27", estado.rotuloFolhaDetalhes(recursosHistorico))
        assertEquals("11/08/26 a 10/02/27", estado.periodoResumoVisivel.rotuloIntervalo(recursosHistorico))
    }

    @Test
    fun `Mes de RH segue sem ano no rotulo e no nome do arquivo`() {
        assertEquals("11/10 a 10/11", mesRh.rotuloIntervalo(recursosHistorico))
        assertEquals("11/10 a 10/11", estadoCiclo(ciclo = false).rotulosDoResumo(recursosHistorico).intervalo)
        assertEquals("Mês de RH · 11/10 a 10/11", estadoCiclo(ciclo = false).rotuloFolhaDetalhes(recursosHistorico))
        assertEquals("meuponto_relatorio_11_10-10_11.csv", nomeArquivoCsv(mesRh))
    }

    @Test
    fun `nome do arquivo do ciclo leva o ano para nao repetir entre ciclos`() {
        assertEquals("meuponto_relatorio_11_08_26-10_02_27.csv", nomeArquivoCsv(ciclo))
        val outroAno = PeriodoHistorico(LocalDate.of(2027, 8, 11), LocalDate.of(2028, 2, 10), DIA_FECHAMENTO_CICLO)
        assertEquals("meuponto_relatorio_11_08_27-10_02_28.csv", nomeArquivoCsv(outroAno))
    }

    @Test
    fun `periodo anterior e proximo falham explicitamente num ciclo`() {
        val anterior = assertThrows(IllegalStateException::class.java) { ciclo.periodoAnterior() }
        val proximo = assertThrows(IllegalStateException::class.java) { ciclo.proximoPeriodo() }

        assertEquals(true, anterior.message!!.contains("ciclo do banco"))
        assertEquals(true, proximo.message!!.contains("ciclo do banco"))
    }

    @Test
    fun `periodo anterior e proximo do Mes de RH seguem iguais`() {
        assertEquals(PeriodoHistorico(LocalDate.of(2026, 9, 11), LocalDate.of(2026, 10, 10), 11), mesRh.periodoAnterior())
        assertEquals(PeriodoHistorico(LocalDate.of(2026, 11, 11), LocalDate.of(2026, 12, 10), 11), mesRh.proximoPeriodo())
    }

    @Test
    fun `exportar no modo Ciclo com dias ja carregados usa os dias do ciclo e o nome com ano`() = runTest {
        val gerarResumo = mockk<GerarResumoPeriodoUseCase>()
        val exportarCsv = mockk<ExportarRelatorioCsvUseCase>()
        val ajustes = mockk<AjusteSaldoRepository>()
        coEvery { ajustes.buscarPorPeriodo(1L, any(), any()) } returns emptyList()
        val resumo = slot<GerarResumoPeriodoUseCase.ResumoPeriodo>()
        every { exportarCsv(capture(resumo)) } returns "csv"
        // Dias do ciclo inteiro mais um dia antes e um depois, que devem ficar de fora.
        val dias = (-1L..184L).map {
            InfoDiaHistorico(resumoDia = ResumoDia(data = LocalDate.of(2026, 8, 11).plusDays(it)))
        }
        val estado = estadoCiclo(ciclo = true).copy(diasHistorico = dias)

        val csv = HistoryExportador(gerarResumo, exportarCsv, ajustes).gerarCsv(estado, empregoIdAtual = 1L)

        assertEquals("csv", csv)
        assertEquals(ciclo, estado.periodoResumoVisivel)
        val datas = resumo.captured.resumos.map { it.data }
        assertEquals(184, datas.size)
        assertEquals(LocalDate.of(2026, 8, 11), datas.first())
        assertEquals(LocalDate.of(2027, 2, 10), datas.last())
        coVerify(exactly = 0) { gerarResumo(any(), any(), any(), any()) }
        assertEquals("meuponto_relatorio_11_08_26-10_02_27.csv", nomeArquivoCsv(estado.periodoResumoVisivel))
    }
}
