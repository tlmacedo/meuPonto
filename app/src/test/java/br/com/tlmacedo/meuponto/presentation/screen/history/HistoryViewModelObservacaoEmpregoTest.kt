package br.com.tlmacedo.meuponto.presentation.screen.history

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Observação do emprego ativo e exportação (review do PR #100, item C). */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelObservacaoEmpregoTest {

    private val h = HistoryVmHarness()

    @Before
    fun setUp() = h.preparar()

    @After
    fun tearDown() = h.encerrar()

    @Test
    fun `CancellationException na observacao do emprego nao vira erro`() {
        every { h.obterEmpregoAtivoUseCase.observar() } returns flow { throw CancellationException("cancelada") }

        val viewModel = h.criarViewModel()

        assertNull(viewModel.uiState.value.erroCarga)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `falha na observacao cancela a carga e o resumo em voo`() {
        every { h.obterEmpregoAtivoUseCase.observar() } returns flow {
            emit(h.empregoAtivo.value)
            throw IOException("falha depois da primeira emissao")
        }

        val viewModel = h.criarViewModel()

        assertNotNull(viewModel.uiState.value.erroCarga)
        // As cargas lançadas pela emissão foram canceladas antes de rodar.
        verify(exactly = 0) { h.pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) }
    }

    @Test
    fun `falha na observacao com janela pedida pendente reverte a janela e nao fica carregando`() {
        val porta = CompletableDeferred<Unit>()
        every { h.obterEmpregoAtivoUseCase.observar() } returns flow {
            emit(h.empregoAtivo.value)
            porta.await()
            throw IOException("falha depois da primeira emissao")
        }
        val viewModel = h.criarViewModel()
        viewModel.carregarMesAnterior()
        assertTrue(viewModel.uiState.value.carregandoJanela)

        porta.complete(Unit)
        h.avancar()

        assertFalse(viewModel.uiState.value.carregandoJanela)
        assertNotNull(viewModel.uiState.value.erroCarga)
    }

    @Test
    fun `carregar mais sem emprego atual mantem o erro e tenta de novo`() {
        every { h.obterEmpregoAtivoUseCase.observar() } returns flow { throw IOException("sem emprego") }
        val viewModel = h.criarViewModel()
        assertNotNull(viewModel.uiState.value.erroCarga)

        viewModel.carregarMaisComFiltro()
        h.avancar()

        verify(exactly = 2) { h.obterEmpregoAtivoUseCase.observar() }
        assertNotNull(viewModel.uiState.value.erroCarga)
    }

    @Test
    fun `retry cujo emprego vem nulo limpa o erro de carga`() {
        var chamadas = 0
        every { h.obterEmpregoAtivoUseCase.observar() } answers {
            if (chamadas++ == 0) flow { throw IOException("falha") } else flow { emit(null) }
        }
        val viewModel = h.criarViewModel()
        assertNotNull(viewModel.uiState.value.erroCarga)

        viewModel.tentarDeNovo()
        h.avancar()

        assertTrue(viewModel.uiState.value.semEmprego)
        assertNull(viewModel.uiState.value.erroCarga)
    }

    @Test
    fun `recarregar nao duplica coletores do emprego ativo`() {
        val viewModel = h.criarViewModel()
        assertEquals(1, h.empregoAtivo.subscriptionCount.value)

        viewModel.recarregar()
        h.avancar()
        viewModel.recarregar()
        h.avancar()

        assertEquals(1, h.empregoAtivo.subscriptionCount.value)
        // Uma leitura da configuração por emissão: abertura + 2 recargas, sem coletores extras.
        coVerify(exactly = 3) { h.configuracaoEmpregoRepository.buscarPorEmpregoId(1L) }
    }

    @Test
    fun `tentar de novo depois da falha le a configuracao uma vez por tentativa`() {
        every { h.configuracaoEmpregoRepository.observarPorEmpregoId(any()) } returns flow { throw IOException("x") }
        coEvery { h.configuracaoEmpregoRepository.buscarPorEmpregoId(any()) } throws IOException("sem configuração")
        val viewModel = h.criarViewModel()
        assertNotNull(viewModel.uiState.value.erroCarga)

        viewModel.tentarDeNovo()
        h.avancar()

        // Abertura + uma tentativa: o coletor que falhou não sobra para ler de novo.
        coVerify(exactly = 2) { h.configuracaoEmpregoRepository.buscarPorEmpregoId(1L) }
    }

    @Test
    fun `CancellationException ao exportar o CSV nao vira erro nem deixa o botao preso`() {
        coEvery { h.gerarResumoPeriodoUseCase(any(), any(), any()) } throws CancellationException("cancelada")
        val viewModel = h.criarViewModel()

        viewModel.exportarParaCsv()
        h.avancar()

        val estado = viewModel.uiState.value
        assertNull(estado.errorMessage)
        assertNull(estado.csvParaExportar)
        assertFalse(estado.isExporting)
    }
}
