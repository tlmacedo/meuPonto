package br.com.tlmacedo.meuponto.presentation.screen.history

import io.mockk.every
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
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
}
