package br.com.tlmacedo.meuponto.presentation.screen.home.search

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class HomeDaySearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>()
    private val pontoRepository = mockk<PontoRepository>()
    private val ausenciaRepository = mockk<AusenciaRepository>()
    private val feriadoRepository = mockk<FeriadoRepository>()
    private val ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    private val listarPendenciasPontoUseCase = mockk<ListarPendenciasPontoUseCase>()

    private val emprego = Emprego(
        id = 3,
        nome = "Empresa",
        dataInicioTrabalho = LocalDate.now()
    )
    private val ponto = Ponto(
        id = 8,
        empregoId = emprego.id,
        dataHora = LocalDateTime.of(LocalDate.now(), LocalTime.of(8, 0)),
        horaConsiderada = LocalTime.of(8, 0),
        observacao = "Visita técnica"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        coEvery { obterEmpregoAtivoUseCase() } returns
                ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        coEvery { ausenciaRepository.buscarPorEmprego(emprego.id) } returns emptyList()
        coEvery { feriadoRepository.buscarPorEmprego(emprego.id) } returns emptyList()
        coEvery {
            listarPendenciasPontoUseCase.invokeComPrecarregados(
                emprego.id, any(), any(), any(), any(), any(), any()
            )
        } returns emptyPendingResult()
        io.mockk.every { pontoRepository.listarPorEmprego(emprego.id) } returns flowOf(listOf(ponto))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `abre carrega pesquisa e fecha limpando estado`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.openSearch()
        runCurrent()
        // loadIndex() faz withContext(Dispatchers.Default) (dispatcher real) para montar o
        // índice; envolver essa espera em withTimeout() aqui correria contra o relógio VIRTUAL
        // do StandardTestDispatcher e dispararia um timeout falso quase instantâneo assim que o
        // scheduler de teste ficasse ocioso, mesmo com o trabalho real ainda em andamento em
        // outro dispatcher. first{} apenas suspende até a emissão real chegar, sem essa corrida.
        viewModel.contentState.first { !it.isLoading }
        viewModel.updateQuery("visita tecnica")

        assertTrue(viewModel.searchActive.value)
        assertFalse(viewModel.contentState.value.isLoading)
        assertNull(viewModel.contentState.value.error)
        assertEquals(
            DiaSearchCategory.COMENTARIO,
            viewModel.contentState.value.results.single().category
        )

        viewModel.closeSearch()

        assertFalse(viewModel.searchActive.value)
        assertTrue(viewModel.query.value.isEmpty())
        assertTrue(viewModel.contentState.value.results.isEmpty())
    }

    @Test
    fun `restaura busca ativa e consulta pelo SavedStateHandle`() = runTest(dispatcher) {
        val viewModel = createViewModel(
            SavedStateHandle(
                mapOf(
                    "home_day_search_active" to true,
                    "home_day_search_query" to "entrada 08:00"
                )
            )
        )

        runCurrent()
        // loadIndex() faz withContext(Dispatchers.Default) (dispatcher real) para montar o
        // índice; envolver essa espera em withTimeout() aqui correria contra o relógio VIRTUAL
        // do StandardTestDispatcher e dispararia um timeout falso quase instantâneo assim que o
        // scheduler de teste ficasse ocioso, mesmo com o trabalho real ainda em andamento em
        // outro dispatcher. first{} apenas suspende até a emissão real chegar, sem essa corrida.
        viewModel.contentState.first { !it.isLoading }

        assertTrue(viewModel.searchActive.value)
        assertEquals("entrada 08:00", viewModel.query.value)
        assertEquals(
            DiaSearchCategory.PONTO,
            viewModel.contentState.value.results.single().category
        )
    }

    private val context = mockk<Context> { every { resources } returns recursosDeArquivo() }

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        HomeDaySearchViewModel(
            context = context,
            textos = resolvedorDeTeste(context),
            savedStateHandle = savedStateHandle,
            obterEmpregoAtivoUseCase = obterEmpregoAtivoUseCase,
            pontoRepository = pontoRepository,
            ausenciaRepository = ausenciaRepository,
            feriadoRepository = feriadoRepository,
            ajusteSaldoRepository = ajusteSaldoRepository,
            listarPendenciasPontoUseCase = listarPendenciasPontoUseCase
        )

    private fun emptyPendingResult() = ListarPendenciasPontoUseCase.ResultadoPendencias(
        bloqueados = emptyList(),
        pendentes = emptyList(),
        informativos = emptyList(),
        emAndamento = emptyList(),
        normais = emptyList()
    )
}
