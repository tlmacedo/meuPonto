package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.DiaComHoraExtra
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ListarDiasComHoraExtraUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HorasExtrasViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase
    private lateinit var listarDiasComHoraExtraUseCase: ListarDiasComHoraExtraUseCase
    private lateinit var viewModel: HorasExtrasViewModel

    private val empregoAtivo = mockk<Emprego>(relaxed = true) {
        every { id } returns 1L
    }

    @Before
    fun setup() {
        obterEmpregoAtivoUseCase = mockk()
        listarDiasComHoraExtraUseCase = mockk()
        viewModel = HorasExtrasViewModel(obterEmpregoAtivoUseCase, listarDiasComHoraExtraUseCase)
    }

    @Test
    fun `deve buscar dias com hora extra quando as duas datas forem selecionadas`() = runTest {
        val dataInicio = LocalDate.of(2026, 9, 1)
        val dataFim = LocalDate.of(2026, 9, 5)
        val diasEsperados = listOf(
            DiaComHoraExtra(data = dataInicio, saldoMinutos = 90, justificativa = "Fechamento mensal")
        )
        coEvery { obterEmpregoAtivoUseCase() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(empregoAtivo)
        coEvery { listarDiasComHoraExtraUseCase(1L, dataInicio, dataFim) } returns diasEsperados

        viewModel.onAction(HorasExtrasAction.AlterarDataInicio(dataInicio))
        viewModel.onAction(HorasExtrasAction.AlterarDataFim(dataFim))

        assertEquals(diasEsperados, viewModel.uiState.value.dias)
        assertTrue(!viewModel.uiState.value.isLoading)
    }

    @Test
    fun `data final anterior a data inicial deve emitir mensagem de erro e nao buscar`() = runTest {
        val dataInicio = LocalDate.of(2026, 9, 10)
        val dataFimInvalida = LocalDate.of(2026, 9, 1)

        viewModel.onAction(HorasExtrasAction.AlterarDataInicio(dataInicio))

        viewModel.eventos.test {
            viewModel.onAction(HorasExtrasAction.AlterarDataFim(dataFimInvalida))
            val evento = awaitItem()
            assertTrue(evento is HorasExtrasEvent.MostrarMensagem)
        }
        assertTrue(viewModel.uiState.value.dias.isEmpty())
    }

    @Test
    fun `sem emprego cadastrado deve emitir mensagem e manter lista vazia`() = runTest {
        val dataInicio = LocalDate.of(2026, 9, 1)
        val dataFim = LocalDate.of(2026, 9, 5)
        coEvery { obterEmpregoAtivoUseCase() } returns ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado

        viewModel.onAction(HorasExtrasAction.AlterarDataInicio(dataInicio))
        viewModel.eventos.test {
            viewModel.onAction(HorasExtrasAction.AlterarDataFim(dataFim))
            val evento = awaitItem()
            assertTrue(evento is HorasExtrasEvent.MostrarMensagem)
        }
        assertTrue(viewModel.uiState.value.dias.isEmpty())
    }
}
