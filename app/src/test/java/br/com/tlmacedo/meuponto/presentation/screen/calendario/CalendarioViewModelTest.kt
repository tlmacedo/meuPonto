package br.com.tlmacedo.meuponto.presentation.screen.calendario

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.presentation.screen.history.MontarDiasHistoricoUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>(relaxed = true)
    private val configuracaoEmpregoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    private val pontoRepository = mockk<PontoRepository>(relaxed = true)
    private val ausenciaRepository = mockk<AusenciaRepository>(relaxed = true)
    private val feriadoRepository = mockk<FeriadoRepository>(relaxed = true)
    private val ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    private val montarDiasHistoricoUseCase = mockk<MontarDiasHistoricoUseCase>(relaxed = true)
    private val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)

    private lateinit var viewModel: CalendarioViewModel

    private val empregoFake = mockk<Emprego>(relaxed = true) {
        every { id } returns 1L
        every { nome } returns "Emprego Teste"
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { obterEmpregoAtivoUseCase.observar() } returns MutableStateFlow(empregoFake)
        coEvery { preferenciasRepository.isCalendarioGeralVisualizacaoLista() } returns false
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        every { ausenciaRepository.observarAtivasPorEmprego(any()) } returns flowOf(emptyList())
        every { feriadoRepository.observarTodosAtivos() } returns flowOf(emptyList())
        every { ajusteSaldoRepository.observarPorEmprego(any()) } returns flowOf(emptyList())

        viewModel = CalendarioViewModel(
            obterEmpregoAtivoUseCase,
            configuracaoEmpregoRepository,
            pontoRepository,
            ausenciaRepository,
            feriadoRepository,
            ajusteSaldoRepository,
            montarDiasHistoricoUseCase,
            preferenciasRepository
        )
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `selecionar Feriados desmarca Todos`() {
        viewModel.alternarCamada(CamadaCalendario.FERIADOS)

        assertEquals(setOf(CamadaCalendario.FERIADOS), viewModel.uiState.value.camadasAtivas)
    }

    @Test
    fun `selecionar Todos depois de Feriados volta a mostrar tudo`() {
        viewModel.alternarCamada(CamadaCalendario.FERIADOS)
        viewModel.alternarCamada(CamadaCalendario.TODOS)

        assertEquals(setOf(CamadaCalendario.TODOS), viewModel.uiState.value.camadasAtivas)
    }

    @Test
    fun `desmarcar o unico chip ativo volta para Todos`() {
        viewModel.alternarCamada(CamadaCalendario.FERIADOS)
        viewModel.alternarCamada(CamadaCalendario.FERIADOS)

        assertEquals(setOf(CamadaCalendario.TODOS), viewModel.uiState.value.camadasAtivas)
    }

    @Test
    fun `fab cria diretamente quando so Ausencias esta ativo`() {
        viewModel.alternarCamada(CamadaCalendario.AUSENCIAS)

        assertTrue(viewModel.uiState.value.fabCriaDiretamente)
    }

    @Test
    fun `fab abre menu quando Feriados e Ausencias estao ativos juntos`() {
        viewModel.alternarCamada(CamadaCalendario.FERIADOS)
        viewModel.alternarCamada(CamadaCalendario.AUSENCIAS)

        assertTrue(setOf(CamadaCalendario.FERIADOS, CamadaCalendario.AUSENCIAS) == viewModel.uiState.value.camadasAtivas)
        assertEquals(false, viewModel.uiState.value.fabCriaDiretamente)
    }

    @Test
    fun `nao avanca mes alem do limite de um ano`() {
        val limite = YearMonth.now().plusYears(1)
        repeat(13) { viewModel.carregarProximoMes() }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(limite, viewModel.uiState.value.mesMaisRecenteCarregado)
    }

    @Test
    fun `emprego nulo limpa os dias do calendario`() {
        every { obterEmpregoAtivoUseCase.observar() } returns MutableStateFlow(null)
        val vmSemEmprego = CalendarioViewModel(
            obterEmpregoAtivoUseCase,
            configuracaoEmpregoRepository,
            pontoRepository,
            ausenciaRepository,
            feriadoRepository,
            ajusteSaldoRepository,
            montarDiasHistoricoUseCase,
            preferenciasRepository
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vmSemEmprego.uiState.value.diasHistorico.isEmpty())
        assertEquals(false, vmSemEmprego.uiState.value.isLoading)
    }
}
