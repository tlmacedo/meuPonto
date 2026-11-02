package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.feriado.ImportarFeriadosNacionaisUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Troca do emprego ativo no Histórico: nada do emprego anterior pode ficar sob o nome do novo. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTrocaEmpregoTest {

    private val testDispatcher = StandardTestDispatcher()

    private val pontoRepository = mockk<PontoRepository>(relaxed = true)
    private val ausenciaRepository = mockk<AusenciaRepository>(relaxed = true)
    private val feriadoRepository = mockk<FeriadoRepository>(relaxed = true)
    private val versaoJornadaRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    private val configuracaoEmpregoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    private val montarDiasMock = mockk<MontarDiasHistoricoUseCase>(relaxed = true)
    private val calcularBancoHorasUseCase = mockk<CalcularBancoHorasUseCase>(relaxed = true)
    private val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>(relaxed = true)
    private val ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    private val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    private val gerarResumoPeriodoUseCase = mockk<GerarResumoPeriodoUseCase>(relaxed = true)
    private val exportarRelatorioCsvUseCase = mockk<ExportarRelatorioCsvUseCase>(relaxed = true)
    private val resolverFotoPontoUseCase = mockk<ResolverFotoPontoUseCase>(relaxed = true)

    private val relogio = relogioFixoEm(LocalDate.of(2026, 10, 25))
    private val hoje = LocalDate.now(relogio)
    private val empregoAtivo = MutableStateFlow<Emprego?>(null)

    private fun resultadoCom(saldo: Int) = ResultadoDiasHistorico(
        diasHistorico = emptyList(),
        saldosAcumulados = mapOf(hoje to saldo),
        resumoPeriodo = ResumoPeriodo(),
        todasAusencias = emptyList(),
        todosFeriados = emptyList()
    )

    private fun admissaoHa(meses: Long): LocalDate = hoje.minusMonths(meses).withDayOfMonth(10)

    private fun limiteDe(admissao: LocalDate): YearMonth =
        YearMonth.from(admissao.withDayOfMonth(1).minusDays(30))

    private fun emprego(idEmprego: Long, admissao: LocalDate? = admissaoHa(40)) = mockk<Emprego>(relaxed = true) {
        every { id } returns idEmprego
        every { nome } returns "Emprego $idEmprego"
        every { dataInicioTrabalho } returns admissao
    }

    /** Faz a montagem dos dias do emprego [id] esperar [portao] antes de devolver [saldo]. */
    private fun montagemDoEmprego(id: Long, portao: CompletableDeferred<Unit>?, saldo: Int) {
        coEvery {
            montarDiasMock(id, any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } coAnswers {
            portao?.await()
            resultadoCom(saldo)
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { obterEmpregoAtivoUseCase.observar() } returns empregoAtivo
        every { preferenciasRepository.observarHistoricoVisualizacaoCalendario() } returns flowOf(true)
        every { preferenciasRepository.observarResumoPeriodoItensVisiveis() } returns flowOf(emptySet())
        every { preferenciasRepository.observarResumoPeriodoOrdemItens() } returns flowOf(emptyList())
        every { preferenciasRepository.observarDicaArrastarResumoVista() } returns flowOf(false)
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        every { ausenciaRepository.observarAtivasPorEmprego(any()) } returns flowOf(emptyList())
        every { feriadoRepository.observarTodosAtivos() } returns flowOf(emptyList())
        every { feriadoRepository.observarTodos() } returns flowOf(emptyList())
        every { ajusteSaldoRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        coEvery { versaoJornadaRepository.buscarVigente(any()) } returns null
        every { pontoRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { versaoJornadaRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { configuracaoEmpregoRepository.observarPorEmpregoId(any()) } returns flowOf(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun criarViewModel(primeiro: Emprego): HistoryViewModel {
        empregoAtivo.value = primeiro
        val viewModel = HistoryViewModel(
            pontoRepository, ausenciaRepository, feriadoRepository, versaoJornadaRepository,
            configuracaoEmpregoRepository, montarDiasMock, calcularBancoHorasUseCase, obterEmpregoAtivoUseCase,
            ajusteSaldoRepository, preferenciasRepository, gerarResumoPeriodoUseCase, exportarRelatorioCsvUseCase,
            resolverFotoPontoUseCase, mockk<ImportarFeriadosNacionaisUseCase>(relaxed = true), SavedStateHandle(), relogio
        )
        avancar()
        return viewModel
    }

    private fun avancar() = testDispatcher.scheduler.advanceUntilIdle()

    @Test
    fun `trocar A para B zera os dados de A antes da carga de B chegar`() {
        montagemDoEmprego(1L, null, 111)
        val viewModel = criarViewModel(emprego(1L))
        viewModel.abrirDia(hoje)
        assertEquals(mapOf(hoje to 111), viewModel.uiState.value.saldosAcumuladosPorDia)

        montagemDoEmprego(2L, CompletableDeferred(), 222)
        empregoAtivo.value = emprego(2L)
        avancar()

        val estado = viewModel.uiState.value
        assertEquals("Emprego 2", estado.nomeEmprego)
        assertTrue(estado.saldosAcumuladosPorDia.isEmpty())
        assertTrue(estado.diasHistorico.isEmpty())
        assertEquals(0, estado.saldoInicialPeriodo)
        assertEquals(ResumoPeriodo(), estado.resumoPeriodo)
        assertNull(estado.periodoDoResumo)
        assertFalse(estado.resumoEmDia)
        assertNull(estado.diaAberto)
        assertTrue(estado.isLoading)
        assertNull(estado.erroCarga)
        assertEquals(estado.mesMaisAntigoCarregado, estado.janelaRecebidaAntigo)
        assertEquals(estado.mesMaisRecenteCarregado, estado.janelaRecebidaRecente)
    }

    @Test
    fun `quando a carga de B chega ela substitui o estado vazio`() {
        montagemDoEmprego(1L, null, 111)
        val viewModel = criarViewModel(emprego(1L))
        val portao = CompletableDeferred<Unit>()
        montagemDoEmprego(2L, portao, 222)
        empregoAtivo.value = emprego(2L)
        avancar()

        portao.complete(Unit)
        avancar()

        assertEquals(mapOf(hoje to 222), viewModel.uiState.value.saldosAcumuladosPorDia)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `falha na carga de B nao deixa dias de A na tela`() {
        montagemDoEmprego(1L, null, 111)
        val viewModel = criarViewModel(emprego(1L))

        coEvery {
            montarDiasMock(2L, any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } throws IllegalStateException("falha de B")
        empregoAtivo.value = emprego(2L)
        avancar()

        val estado = viewModel.uiState.value
        assertTrue(estado.saldosAcumuladosPorDia.isEmpty())
        assertTrue(estado.diasHistorico.isEmpty())
        assertNotNull(estado.erroCarga)
        assertFalse(estado.isLoading)
    }

    @Test
    fun `recarga do mesmo emprego nao zera os dados`() {
        montagemDoEmprego(1L, null, 111)
        val viewModel = criarViewModel(emprego(1L))

        montagemDoEmprego(1L, CompletableDeferred(), 333)
        empregoAtivo.value = emprego(1L)
        avancar()

        assertEquals(mapOf(hoje to 111), viewModel.uiState.value.saldosAcumuladosPorDia)
    }

    @Test
    fun `trocar para emprego admitido este mes encolhe a janela ao novo limite`() {
        montagemDoEmprego(1L, null, 111)
        val viewModel = criarViewModel(emprego(1L, admissaoHa(40)))

        val admissaoB = hoje.withDayOfMonth(1)
        montagemDoEmprego(2L, null, 222)
        empregoAtivo.value = emprego(2L, admissaoB)
        avancar()

        val estado = viewModel.uiState.value
        assertEquals(limiteDe(admissaoB), estado.mesMaisAntigoPermitido)
        assertEquals(limiteDe(admissaoB), estado.mesMaisAntigoCarregado)
        assertEquals(admissaoB, estado.dataAdmissao)
    }

    @Test
    fun `trocar de emprego reposiciona a janela na inicial em vez de manter a rolagem de A`() {
        montagemDoEmprego(1L, null, 111)
        val viewModel = criarViewModel(emprego(1L, admissaoHa(40)))
        repeat(10) { viewModel.carregarMesAnterior(); avancar() }
        val inicial = YearMonth.from(hoje).minusMonths(MESES_ANTERIORES_INICIAIS)
        assertTrue(viewModel.uiState.value.mesMaisAntigoCarregado < inicial)

        montagemDoEmprego(2L, null, 222)
        empregoAtivo.value = emprego(2L, admissaoHa(40))
        avancar()

        assertEquals(inicial, viewModel.uiState.value.mesMaisAntigoCarregado)
        assertEquals(YearMonth.from(hoje), viewModel.uiState.value.mesMaisRecenteCarregado)
    }

    @Test
    fun `falha no resumo do mes de RH usa texto especifico sem a causa tecnica`() {
        montagemDoEmprego(1L, null, 111)
        val viewModel = criarViewModel(emprego(1L))
        // A janela observa todos os feriados; só o resumo do mês de RH observa os ativos e falha.
        every { feriadoRepository.observarTodosAtivos() } returns
            kotlinx.coroutines.flow.flow { throw IllegalStateException("detalhe tecnico") }

        viewModel.carregarHistorico()
        avancar()

        assertEquals("Não foi possível carregar o resumo deste mês.", viewModel.uiState.value.errorMessage)
    }
}
