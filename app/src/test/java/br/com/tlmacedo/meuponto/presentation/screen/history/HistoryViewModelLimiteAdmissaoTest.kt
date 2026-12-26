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
import io.mockk.coVerify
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Limite da rolagem para trás no ViewModel do Histórico (Onda 1B, Ruling 21). */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelLimiteAdmissaoTest {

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

    private val hoje = LocalDate.now()
    private val mesAtual = YearMonth.from(hoje)
    private val empregoAtivo = MutableStateFlow<Emprego?>(null)

    private val resultadoVazio = ResultadoDiasHistorico(
        diasHistorico = emptyList(),
        saldosAcumulados = emptyMap(),
        resumoPeriodo = ResumoPeriodo(),
        todasAusencias = emptyList(),
        todosFeriados = emptyList()
    )

    /** Emprego com admissão há [meses] meses (dia 10), e o limite esperado pela regra. */
    private fun admissaoHa(meses: Long): LocalDate = hoje.minusMonths(meses).withDayOfMonth(10)

    private fun limiteDe(admissao: LocalDate): YearMonth =
        YearMonth.from(admissao.withDayOfMonth(1).minusDays(30))

    private fun emprego(admissao: LocalDate?, idEmprego: Long = 1L) = mockk<Emprego>(relaxed = true) {
        every { id } returns idEmprego
        every { nome } returns "Emprego $idEmprego"
        every { dataInicioTrabalho } returns admissao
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
        coEvery { montarDiasMock(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns resultadoVazio
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun criarViewModel(admissao: LocalDate?): HistoryViewModel {
        empregoAtivo.value = emprego(admissao)
        val viewModel = HistoryViewModel(
        contextoDeTeste(),
            pontoRepository, ausenciaRepository, feriadoRepository, versaoJornadaRepository,
            configuracaoEmpregoRepository, montarDiasMock, calcularBancoHorasUseCase, obterEmpregoAtivoUseCase,
            ajusteSaldoRepository, preferenciasRepository, gerarResumoPeriodoUseCase, exportarRelatorioCsvUseCase,
            resolverFotoPontoUseCase, mockk<ImportarFeriadosNacionaisUseCase>(relaxed = true), SavedStateHandle()
        )
        avancar()
        return viewModel
    }

    private fun avancar() = testDispatcher.scheduler.advanceUntilIdle()

    @Test
    fun `carregarMesAnterior repetido nunca passa do limite da admissao`() {
        val admissao = admissaoHa(5)
        val limite = limiteDe(admissao)
        val viewModel = criarViewModel(admissao)

        repeat(20) { viewModel.carregarMesAnterior(); avancar() }

        assertEquals(limite, viewModel.uiState.value.janelaPedida.maisAntigo)
        assertFalse(viewModel.uiState.value.podeVoltarMes)
        assertEquals(admissao, viewModel.uiState.value.dataAdmissao)
    }

    @Test
    fun `chamadas apos o limite nao disparam nova carga`() {
        val viewModel = criarViewModel(admissaoHa(4))
        repeat(20) { viewModel.carregarMesAnterior(); avancar() }
        io.mockk.clearMocks(calcularBancoHorasUseCase, answers = false)

        repeat(5) { viewModel.carregarMesAnterior(); avancar() }

        coVerify(exactly = 0) { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) }
    }

    @Test
    fun `irParaMes antes do limite leva ao mes limite`() {
        val admissao = admissaoHa(5)
        val limite = limiteDe(admissao)
        val viewModel = criarViewModel(admissao)

        viewModel.irParaMes(2012, 3)
        avancar()

        val estado = viewModel.uiState.value
        assertEquals(limite, estado.janelaPedida.maisAntigo)
        assertEquals(limite, YearMonth.from(estado.diaVisivel))
    }

    @Test
    fun `irParaDia por salto longo nao reposiciona a janela abaixo do limite`() {
        val admissao = admissaoHa(30)
        val limite = limiteDe(admissao)
        val viewModel = criarViewModel(admissao)

        viewModel.irParaMes(limite.year, limite.monthValue)
        avancar()

        val estado = viewModel.uiState.value
        assertEquals(limite, estado.janelaPedida.maisAntigo)
        assertEquals(limite, YearMonth.from(estado.diaVisivel))
        assertTrue(estado.janelaPedida.maisRecente >= limite)
    }

    @Test
    fun `carregarMaisComFiltro no limite nao carrega nem reinicia a geracao`() {
        val viewModel = criarViewModel(admissaoHa(3))
        repeat(20) { viewModel.carregarMesAnterior(); avancar() }
        val antes = viewModel.uiState.value

        viewModel.carregarMaisComFiltro()
        avancar()

        assertEquals(antes.janelaPedida.maisAntigo, viewModel.uiState.value.janelaPedida.maisAntigo)
        assertEquals(antes.geracaoCarregarMais, viewModel.uiState.value.geracaoCarregarMais)
    }

    @Test
    fun `carregarMaisComFiltro avanca a janela em um mes e reinicia a geracao`() {
        val viewModel = criarViewModel(admissaoHa(12))
        val antes = viewModel.uiState.value
        assertTrue(antes.podeVoltarMes)

        viewModel.carregarMaisComFiltro()
        avancar()

        val depois = viewModel.uiState.value
        assertEquals(antes.janelaPedida.maisAntigo.minusMonths(1), depois.janelaPedida.maisAntigo)
        assertEquals(antes.geracaoCarregarMais + 1, depois.geracaoCarregarMais)
    }

    @Test
    fun `trocar de emprego com outra admissao recalcula o limite`() {
        val primeira = admissaoHa(3)
        val viewModel = criarViewModel(primeira)
        repeat(20) { viewModel.carregarMesAnterior(); avancar() }
        assertEquals(limiteDe(primeira), viewModel.uiState.value.janelaPedida.maisAntigo)

        val segunda = admissaoHa(10)
        empregoAtivo.value = emprego(segunda, idEmprego = 2L)
        avancar()
        assertEquals(limiteDe(segunda), viewModel.uiState.value.mesMaisAntigoPermitido)
        assertTrue(viewModel.uiState.value.podeVoltarMes)

        repeat(30) { viewModel.carregarMesAnterior(); avancar() }
        assertEquals(limiteDe(segunda), viewModel.uiState.value.janelaPedida.maisAntigo)
    }

    @Test
    fun `emprego sem admissao usa cinco anos antes do mes atual`() {
        val viewModel = criarViewModel(null)

        repeat(80) { viewModel.carregarMesAnterior(); avancar() }

        assertEquals(mesAtual.minusYears(5), viewModel.uiState.value.janelaPedida.maisAntigo)
        assertFalse(viewModel.uiState.value.podeVoltarMes)
    }

    @Test
    fun `admissao recente limita a janela inicial ao mes limite`() {
        val admissao = hoje.withDayOfMonth(1)
        val viewModel = criarViewModel(admissao)

        assertEquals(limiteDe(admissao), viewModel.uiState.value.janelaPedida.maisAntigo)
    }
}
