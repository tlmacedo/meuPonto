// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryActionTest.kt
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
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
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

/**
 * Testes de [HistoryViewModel.onAction] e do evento [HistoryUiEvent] de exportação.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryActionTest {

    private val testDispatcher = StandardTestDispatcher()

    private val pontoRepository = mockk<PontoRepository>(relaxed = true)
    private val ausenciaRepository = mockk<AusenciaRepository>(relaxed = true)
    private val feriadoRepository = mockk<FeriadoRepository>(relaxed = true)
    private val versaoJornadaRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    private val configuracaoEmpregoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    private val montarDiasHistoricoUseCase = mockk<MontarDiasHistoricoUseCase>(relaxed = true)
    private val calcularBancoHorasUseCase = mockk<CalcularBancoHorasUseCase>(relaxed = true)
    private val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>(relaxed = true)
    private val ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    private val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    private val gerarResumoPeriodoUseCase = mockk<GerarResumoPeriodoUseCase>(relaxed = true)
    private val exportarRelatorioCsvUseCase = mockk<ExportarRelatorioCsvUseCase>(relaxed = true)
    private val resolverFotoPontoUseCase = mockk<ResolverFotoPontoUseCase>(relaxed = true)

    private val empregoFake = mockk<Emprego>(relaxed = true) {
        every { id } returns 1L
        every { nome } returns "Emprego Teste"
        every { dataInicioTrabalho } returns null
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { obterEmpregoAtivoUseCase.observar() } returns MutableStateFlow(empregoFake)
        every { preferenciasRepository.observarHistoricoVisualizacaoCalendario() } returns MutableStateFlow(false)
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
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } returns 0
        coEvery { montarDiasHistoricoUseCase(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns
            ResultadoDiasHistorico(
                diasHistorico = emptyList(),
                saldosAcumulados = emptyMap(),
                resumoPeriodo = ResumoPeriodo(),
                todasAusencias = emptyList(),
                todosFeriados = emptyList()
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val relogio = relogioFixoEm(LocalDate.of(2026, 10, 25))
    private val hoje = LocalDate.now(relogio)

    private fun criarViewModel(): HistoryViewModel {
        val viewModel = HistoryViewModel(
            pontoRepository,
            ausenciaRepository,
            feriadoRepository,
            versaoJornadaRepository,
            configuracaoEmpregoRepository,
            montarDiasHistoricoUseCase,
            calcularBancoHorasUseCase,
            obterEmpregoAtivoUseCase,
            ajusteSaldoRepository,
            preferenciasRepository,
            gerarResumoPeriodoUseCase,
            exportarRelatorioCsvUseCase,
            resolverFotoPontoUseCase,
            mockk<br.com.tlmacedo.meuponto.domain.usecase.feriado.ImportarFeriadosNacionaisUseCase>(relaxed = true),
            SavedStateHandle(),
            relogio
        )
        testDispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    private fun HistoryViewModel.executar(action: HistoryAction) {
        onAction(action)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `AbrirDia e FecharDia controlam o painel do dia`() {
        val viewModel = criarViewModel()
        val dia = LocalDate.of(2026, 3, 2)

        assertEquals(null, viewModel.uiState.value.diaAberto)
        viewModel.executar(HistoryAction.AbrirDia(dia))
        assertEquals(dia, viewModel.uiState.value.diaAberto)
        viewModel.executar(HistoryAction.FecharDia)
        assertEquals(null, viewModel.uiState.value.diaAberto)
    }

    @Test
    fun `onAction encaminha cada acao para o comportamento atual`() {
        val viewModel = criarViewModel()
        val dia = LocalDate.of(2026, 3, 2)

        viewModel.executar(HistoryAction.AlterarFiltro(FiltroHistorico.FERIADOS))
        assertEquals(setOf(FiltroHistorico.FERIADOS), viewModel.uiState.value.filtrosAtivos)

        viewModel.executar(HistoryAction.LimparFiltros)
        assertTrue(viewModel.uiState.value.filtrosAtivos.isEmpty())

        val resumoAntes = viewModel.uiState.value.resumoExpandido
        viewModel.executar(HistoryAction.ToggleResumoExpandido)
        assertEquals(!resumoAntes, viewModel.uiState.value.resumoExpandido)

        viewModel.executar(HistoryAction.ToggleVisualizacao)
        assertTrue(viewModel.uiState.value.visualizacaoCalendario)
        coVerify(exactly = 1) { preferenciasRepository.definirHistoricoVisualizacaoCalendario(true) }

        val itens = setOf(ResumoPeriodoCardItem.SALDO)
        val ordem = listOf(ResumoPeriodoCardItem.SALDO)
        viewModel.executar(HistoryAction.SalvarResumoConfig(itens, ordem))
        assertEquals(itens, viewModel.uiState.value.resumoPeriodoItensVisiveis)
        coVerify(exactly = 1) { preferenciasRepository.definirResumoPeriodoItensVisiveis(setOf("SALDO")) }

        viewModel.executar(HistoryAction.DispensarDicaArrastar)
        coVerify(exactly = 1) { preferenciasRepository.marcarDicaArrastarResumoVista() }

        val resumoDominio = mockk<GerarResumoPeriodoUseCase.ResumoPeriodo>(relaxed = true)
        coEvery { gerarResumoPeriodoUseCase(any(), any(), any(), any()) } returns resumoDominio
        every { exportarRelatorioCsvUseCase(resumoDominio) } returns "a;b"
        viewModel.executar(HistoryAction.Exportar)
        assertEquals("a;b", viewModel.uiState.value.csvParaExportar)
        assertFalse(viewModel.uiState.value.isExporting)
    }

    @Test
    fun `exportar emite CompartilharCsv com o mesmo texto de antes`() {
        val viewModel = criarViewModel()
        // Alterado de propósito na Onda 1B (Task 6): eixo por janela de meses / mês de RH
        val periodo = viewModel.uiState.value.mesRhVisivel
        val resumoDominio = mockk<GerarResumoPeriodoUseCase.ResumoPeriodo>(relaxed = true)
        coEvery {
            gerarResumoPeriodoUseCase(1L, periodo.dataInicio, periodo.dataFim, any())
        } returns resumoDominio
        every { exportarRelatorioCsvUseCase(resumoDominio) } returns "data;saldo\n2026-03-02;30"

        val eventos = mutableListOf<HistoryUiEvent>()
        val coleta = CoroutineScope(testDispatcher).launch { viewModel.uiEvent.toList(eventos) }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(HistoryAction.Exportar)
        testDispatcher.scheduler.advanceUntilIdle()
        coleta.cancel()

        val nomeEsperado = "meuponto_relatorio_${periodo.descricaoCurta.replace("/", "_")}.csv"
        assertEquals(
            listOf<HistoryUiEvent>(
                HistoryUiEvent.CompartilharCsv("data;saldo\n2026-03-02;30", nomeEsperado)
            ),
            eventos
        )
        assertEquals("data;saldo\n2026-03-02;30", viewModel.uiState.value.csvParaExportar)
    }

    private fun coletarEventos(viewModel: HistoryViewModel): Pair<MutableList<HistoryUiEvent>, kotlinx.coroutines.Job> {
        val eventos = mutableListOf<HistoryUiEvent>()
        val coleta = CoroutineScope(testDispatcher).launch { viewModel.uiEvent.toList(eventos) }
        testDispatcher.scheduler.advanceUntilIdle()
        return eventos to coleta
    }

    @Test
    fun `salvar resumo sem itens emite MostrarMensagem`() {
        val viewModel = criarViewModel()
        val (eventos, coleta) = coletarEventos(viewModel)

        viewModel.executar(HistoryAction.SalvarResumoConfig(emptySet(), emptyList()))
        coleta.cancel()

        assertEquals(
            listOf<HistoryUiEvent>(HistoryUiEvent.MostrarMensagem("Mantenha ao menos um indicador visível.")),
            eventos
        )
    }

    @Test
    fun `falha ao carregar a janela emite MostrarMensagem com o erro`() {
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } throws
            IllegalStateException("falha de leitura")
        val viewModel = criarViewModel()
        val (eventos, coleta) = coletarEventos(viewModel)
        coleta.cancel()

        // Alterado de propósito na Task 11b (fix I3): o usuário vê texto fixo em pt-BR; o técnico vai só ao log.
        val esperado = "Não foi possível carregar o histórico. Tente novamente; se continuar, reinicie o app."
        assertTrue(eventos.contains(HistoryUiEvent.MostrarMensagem(esperado)))
        // A falha também derruba o resumo do mês de RH, que grava o próprio texto em errorMessage.
        assertEquals(esperado, viewModel.uiState.value.erroCarga)
        assertTrue(eventos.contains(HistoryUiEvent.MostrarMensagem("Não foi possível carregar o resumo deste mês.")))
        assertFalse(eventos.any { it is HistoryUiEvent.MostrarMensagem && "falha de leitura" in it.texto })
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `sem emprego ativo nao carrega nada e as acoes de navegacao nao quebram`() {
        every { obterEmpregoAtivoUseCase.observar() } returns flowOf(null)
        val viewModel = criarViewModel()

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.diasHistorico.isEmpty())
        coVerify(exactly = 0) { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) }

        viewModel.executar(HistoryAction.IrParaHoje)
        viewModel.carregarMesAnterior()
        viewModel.definirDiaVisivel(LocalDate.of(2026, 3, 2))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        coVerify(exactly = 0) { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) }
    }

    @Test
    fun `IrParaHoje e IrParaMes encaminham e pedem rolagem para a data`() {
        val viewModel = criarViewModel()
        val (eventos, coleta) = coletarEventos(viewModel)
        val alvo = java.time.YearMonth.from(hoje).minusMonths(4)

        viewModel.executar(HistoryAction.IrParaMes(alvo.year, alvo.monthValue))
        viewModel.executar(HistoryAction.IrParaHoje)
        coleta.cancel()

        assertEquals(
            listOf<HistoryUiEvent>(
                HistoryUiEvent.RolarParaData(diaRepresentativo(alvo, hoje)),
                HistoryUiEvent.RolarParaData(hoje)
            ),
            eventos
        )
        assertEquals(alvo, viewModel.uiState.value.janelaPedida.maisAntigo)
    }

    @Test
    fun `erro ao gerar o CSV emite MostrarMensagem e libera a exportacao`() {
        coEvery { gerarResumoPeriodoUseCase(any(), any(), any(), any()) } throws IllegalStateException("boom")
        val viewModel = criarViewModel()
        val (eventos, coleta) = coletarEventos(viewModel)

        viewModel.executar(HistoryAction.Exportar)
        coleta.cancel()

        assertEquals(
            listOf<HistoryUiEvent>(HistoryUiEvent.MostrarMensagem("Não foi possível gerar o CSV. Tente novamente.")),
            eventos
        )
        assertFalse(viewModel.uiState.value.isExporting)
    }

    @Test
    fun `exportar sem emprego ativo avisa que nao ha CSV e nao deixa a exportacao presa`() {
        every { obterEmpregoAtivoUseCase.observar() } returns flowOf(null)
        val viewModel = criarViewModel()
        val (eventos, coleta) = coletarEventos(viewModel)

        viewModel.executar(HistoryAction.Exportar)
        coleta.cancel()

        // Alterado de propósito (review do PR #100, item F): CSV nulo agora avisa o usuário.
        assertEquals(
            listOf<HistoryUiEvent>(HistoryUiEvent.MostrarMensagem("Não foi possível gerar o CSV neste momento.")),
            eventos
        )
        assertFalse(viewModel.uiState.value.isExporting)
        assertEquals(null, viewModel.uiState.value.csvParaExportar)
    }

    // --- Estados explícitos e rodapé do filtro (Task 11b) ---

    @Test
    fun `CarregarMais sobe a geracao e pede o mes anterior`() {
        val viewModel = criarViewModel()
        val antes = viewModel.uiState.value

        viewModel.executar(HistoryAction.CarregarMais)

        val depois = viewModel.uiState.value
        assertEquals(antes.geracaoCarregarMais + 1, depois.geracaoCarregarMais)
        assertEquals(antes.janelaPedida.maisAntigo.minusMonths(1), depois.janelaPedida.maisAntigo)
    }

    @Test
    fun `sem emprego ativo marca semEmprego e o emprego chegando desmarca`() {
        val emprego = MutableStateFlow<Emprego?>(null)
        every { obterEmpregoAtivoUseCase.observar() } returns emprego
        val viewModel = criarViewModel()
        assertTrue(viewModel.uiState.value.semEmprego)

        emprego.value = empregoFake
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.semEmprego)
    }

    @Test
    fun `falha na carga preenche erroCarga e TentarDeNovo limpa e recarrega`() {
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } throws
            IllegalStateException("falha de leitura")
        val viewModel = criarViewModel()
        assertEquals(
            "Não foi possível carregar o histórico. Tente novamente; se continuar, reinicie o app.",
            viewModel.uiState.value.erroCarga
        )

        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        viewModel.executar(HistoryAction.TentarDeNovo)

        assertEquals(null, viewModel.uiState.value.erroCarga)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `resumo acompanha o mes de RH a vista depois de rolar para outro mes`() {
        val viewModel = criarViewModel()
        assertEquals(viewModel.uiState.value.mesRhVisivel, viewModel.uiState.value.periodoDoResumo)

        viewModel.definirDiaVisivel(hoje.minusMonths(2).withDayOfMonth(15))
        testDispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertEquals(estado.mesRhVisivel, estado.periodoDoResumo)
        assertTrue(estado.resumoEmDia)
    }
}
