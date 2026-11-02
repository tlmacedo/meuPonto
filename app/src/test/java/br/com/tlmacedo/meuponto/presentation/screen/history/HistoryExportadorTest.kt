package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** A exportação pela janela carregada inclui os ajustes de saldo do período (como o mês de RH). */
class HistoryExportadorTest {

    private val gerarResumo = mockk<GerarResumoPeriodoUseCase>()
    private val exportarCsv = mockk<ExportarRelatorioCsvUseCase>()
    private val ajusteRepository = mockk<AjusteSaldoRepository>()
    private val exportador = HistoryExportador(gerarResumo, exportarCsv, ajusteRepository)

    private val diaVisivel = LocalDate.of(2026, 8, 15)

    private fun estadoComMesCompleto(): HistoryUiState {
        val dias = (1..31).map { InfoDiaHistorico(resumoDia = ResumoDia(data = LocalDate.of(2026, 8, it))) }
        return HistoryUiState(diaVisivel = diaVisivel, diasHistorico = dias)
    }

    private fun ajuste(dia: Int, minutos: Int) = AjusteSaldo(
        empregoId = 1L, data = LocalDate.of(2026, 8, dia), minutos = minutos, justificativa = "teste"
    )

    @Test
    fun `janela que cobre o mes soma os ajustes do periodo`() = runTest {
        coEvery { ajusteRepository.buscarPorPeriodo(1L, any(), any()) } returns
            listOf(ajuste(3, 60), ajuste(3, -15), ajuste(20, 30))
        val resumo = slot<GerarResumoPeriodoUseCase.ResumoPeriodo>()
        every { exportarCsv(capture(resumo)) } returns "csv"

        val csv = exportador.gerarCsv(estadoComMesCompleto(), empregoIdAtual = 1L)

        assertEquals("csv", csv)
        assertEquals(75, resumo.captured.totalAjustesMinutos)
    }

    @Test
    fun `ramo do caso de uso recebe os mesmos ajustes que o ramo da janela`() = runTest {
        coEvery { ajusteRepository.buscarPorPeriodo(1L, any(), any()) } returns listOf(ajuste(3, 60))
        val ajustesRecebidos = slot<Map<LocalDate, Int>>()
        coEvery { gerarResumo(1L, any(), any(), capture(ajustesRecebidos)) } returns
            GerarResumoPeriodoUseCase.calcular(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), emptyList())
        every { exportarCsv(any<GerarResumoPeriodoUseCase.ResumoPeriodo>()) } returns "csv"

        // Sem dias carregados a janela não cobre o mês: usa o caso de uso.
        exportador.gerarCsv(HistoryUiState(diaVisivel = diaVisivel), empregoIdAtual = 1L)

        assertEquals(mapOf(LocalDate.of(2026, 8, 3) to 60), ajustesRecebidos.captured)
    }
}
