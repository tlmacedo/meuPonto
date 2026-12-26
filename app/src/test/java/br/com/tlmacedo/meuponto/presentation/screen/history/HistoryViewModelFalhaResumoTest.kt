package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Falha no resumo do mês de RH (review do PR #100, item B): erro explícito e "Tentar de novo". */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelFalhaResumoTest {

    private val h = HistoryVmHarness()
    private var resumoFalha = true

    @Before
    fun setUp() {
        h.preparar()
        // O resumo do mês de RH observa os feriados ativos; a janela observa todos.
        every { h.feriadoRepository.observarTodosAtivos() } answers {
            if (resumoFalha) flow { throw IOException("falha no resumo") } else flowOf(emptyList())
        }
    }

    @After
    fun tearDown() = h.encerrar()

    @Test
    fun `falha ao carregar o resumo marca erroResumo e nao fica como atualizando`() {
        val viewModel = h.criarViewModel()

        val estado = viewModel.uiState.value
        assertTrue(estado.erroResumo)
        assertFalse(estado.resumoEmDia)
    }

    @Test
    fun `tentar de novo o resumo recarrega e limpa o erro`() {
        val viewModel = h.criarViewModel()
        resumoFalha = false

        viewModel.onAction(HistoryAction.TentarResumoDeNovo)
        h.avancar()

        val estado = viewModel.uiState.value
        assertFalse(estado.erroResumo)
        assertTrue(estado.resumoEmDia)
    }

    @Test
    fun `trocar de mes de RH limpa o erro e pede o resumo do mes novo`() {
        val viewModel = h.criarViewModel()
        assertTrue(viewModel.uiState.value.erroResumo)
        resumoFalha = false

        viewModel.definirDiaVisivel(viewModel.uiState.value.diaVisivel.minusMonths(1))
        h.avancar()

        val estado = viewModel.uiState.value
        assertFalse(estado.erroResumo)
        assertEquals(estado.mesRhVisivel, estado.periodoDoResumo)
    }

    @Test
    fun `falha do resumo com numeros anteriores limpa os dias e deixa o resumo fora do ar`() {
        resumoFalha = false
        val viewModel = h.criarViewModel()
        assertTrue(viewModel.uiState.value.resumoEmDia)
        resumoFalha = true

        viewModel.onAction(HistoryAction.TentarResumoDeNovo)
        h.avancar()

        val estado = viewModel.uiState.value
        assertTrue(estado.erroResumo)
        assertFalse(estado.resumoEmDia)
        assertEquals(null, estado.periodoDoResumo)
        assertTrue(viewModel.diasDoMesRh.isEmpty())
    }

    @Test
    fun `exportar com erroResumo nao chama o exportador e avisa o usuario`() {
        val viewModel = h.criarViewModel()
        assertTrue(viewModel.uiState.value.erroResumo)
        val mensagens = mutableListOf<HistoryUiEvent>()
        val coleta = CoroutineScope(h.dispatcher).launch { viewModel.uiEvent.collect { mensagens += it } }

        viewModel.exportarParaCsv()
        h.avancar()
        coleta.cancel()

        coVerify(exactly = 0) { h.gerarResumoPeriodoUseCase(any(), any(), any(), any()) }
        verify(exactly = 0) { h.exportarRelatorioCsvUseCase(any<GerarResumoPeriodoUseCase.ResumoPeriodo>()) }
        // O canal ainda guarda o aviso da falha do resumo; o do CSV vem depois dele.
        assertEquals(HistoryUiEvent.MostrarMensagem(recursosHistorico.getString(R.string.historico_erro_csv)), mensagens.last())
        assertEquals(1, mensagens.count { it == HistoryUiEvent.MostrarMensagem(recursosHistorico.getString(R.string.historico_erro_csv)) })
        assertFalse(viewModel.uiState.value.isExporting)
        assertEquals(null, viewModel.uiState.value.csvParaExportar)
    }

    @Test
    fun `exportar sem erro de resumo exporta como antes`() {
        resumoFalha = false
        val viewModel = h.criarViewModel()
        val periodo = viewModel.uiState.value.mesRhVisivel
        val resumoDominio = mockk<GerarResumoPeriodoUseCase.ResumoPeriodo>(relaxed = true)
        coEvery { h.gerarResumoPeriodoUseCase(1L, periodo.dataInicio, periodo.dataFim, any()) } returns resumoDominio
        every { h.exportarRelatorioCsvUseCase(resumoDominio) } returns "data;saldo\n2026-03-02;30"

        viewModel.exportarParaCsv()
        h.avancar()

        assertEquals("data;saldo\n2026-03-02;30", viewModel.uiState.value.csvParaExportar)
        verify(exactly = 1) { h.exportarRelatorioCsvUseCase(resumoDominio) }
    }

    @Test
    fun `exportar com retry do resumo em voo nao chama o exportador`() {
        val viewModel = h.criarViewModel()
        assertTrue(viewModel.uiState.value.erroResumo)
        // O retry zera o erro logo no início e fica preso: resumo pendente, sem erro e sem dias.
        val comporta = CompletableDeferred<Unit>()
        every { h.feriadoRepository.observarTodosAtivos() } returns flow { comporta.await(); emit(emptyList()) }
        viewModel.tentarResumoDeNovo()
        h.dispatcher.scheduler.runCurrent()
        assertFalse(viewModel.uiState.value.erroResumo)
        assertFalse(viewModel.uiState.value.resumoEmDia)
        val mensagens = mutableListOf<HistoryUiEvent>()
        val coleta = CoroutineScope(h.dispatcher).launch { viewModel.uiEvent.collect { mensagens += it } }

        viewModel.exportarParaCsv()
        h.dispatcher.scheduler.runCurrent()
        coleta.cancel()

        coVerify(exactly = 0) { h.gerarResumoPeriodoUseCase(any(), any(), any(), any()) }
        verify(exactly = 0) { h.exportarRelatorioCsvUseCase(any<GerarResumoPeriodoUseCase.ResumoPeriodo>()) }
        assertEquals(1, mensagens.count { it == HistoryUiEvent.MostrarMensagem(recursosHistorico.getString(R.string.historico_erro_csv)) })
        assertEquals(null, viewModel.uiState.value.csvParaExportar)
        comporta.complete(Unit)
    }
}
