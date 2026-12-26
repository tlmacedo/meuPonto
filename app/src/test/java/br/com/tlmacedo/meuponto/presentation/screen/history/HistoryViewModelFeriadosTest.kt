package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.MonthDay

/**
 * Importação de feriados nacionais e ativar/desativar feriado no [HistoryViewModel]
 * (cenários de feriados do Histórico), mais as opções do FAB e do menu.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelFeriadosTest {

    private val testDispatcher = StandardTestDispatcher()
    private val feriadoRepository = mockk<FeriadoRepository>(relaxed = true)
    private val pontoRepository = mockk<PontoRepository>(relaxed = true)
    private val ausenciaRepository = mockk<AusenciaRepository>(relaxed = true)
    private val ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    private val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    private val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>(relaxed = true)
    private val versaoJornadaRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    private val configuracaoEmpregoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    private val importarFeriadosNacionaisUseCase =
        mockk<ImportarFeriadosNacionaisUseCase>(relaxed = true)

    private val empregoFake = mockk<Emprego>(relaxed = true) {
        every { id } returns 1L
        every { nome } returns "Emprego Teste"
        every { dataInicioTrabalho } returns null
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { obterEmpregoAtivoUseCase.observar() } returns MutableStateFlow(empregoFake)
        every { preferenciasRepository.observarHistoricoVisualizacaoCalendario() } returns flowOf(false)
        every { preferenciasRepository.observarResumoPeriodoItensVisiveis() } returns flowOf(emptySet())
        every { preferenciasRepository.observarResumoPeriodoOrdemItens() } returns flowOf(emptyList())
        every { preferenciasRepository.observarDicaArrastarResumoVista() } returns flowOf(false)
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        every { ausenciaRepository.observarAtivasPorEmprego(any()) } returns flowOf(emptyList())
        every { feriadoRepository.observarTodos() } returns flowOf(emptyList())
        every { feriadoRepository.observarTodosAtivos() } returns flowOf(emptyList())
        every { ajusteSaldoRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { pontoRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { versaoJornadaRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { configuracaoEmpregoRepository.observarPorEmpregoId(any()) } returns flowOf(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun criarViewModel() = HistoryViewModel(
        contextoDeTeste(),
        pontoRepository,
        ausenciaRepository,
        feriadoRepository,
        versaoJornadaRepository,
        configuracaoEmpregoRepository,
        mockk<MontarDiasHistoricoUseCase>(relaxed = true),
        mockk<CalcularBancoHorasUseCase>(relaxed = true),
        obterEmpregoAtivoUseCase,
        ajusteSaldoRepository,
        preferenciasRepository,
        mockk<GerarResumoPeriodoUseCase>(relaxed = true),
        mockk<ExportarRelatorioCsvUseCase>(relaxed = true),
        mockk<ResolverFotoPontoUseCase>(relaxed = true),
        importarFeriadosNacionaisUseCase,
        SavedStateHandle()
    ).also { testDispatcher.scheduler.advanceUntilIdle() }

    /** Coleta as mensagens emitidas enquanto [bloco] roda. */
    private fun coletarMensagens(
        viewModel: HistoryViewModel,
        bloco: () -> Unit
    ): List<String> {
        val mensagens = mutableListOf<String>()
        val escopo = TestScope(testDispatcher)
        val job = escopo.launch {
            viewModel.uiEvent.collect { if (it is HistoryUiEvent.MostrarMensagem) mensagens += it.texto }
        }
        testDispatcher.scheduler.advanceUntilIdle()
        bloco()
        testDispatcher.scheduler.advanceUntilIdle()
        job.cancel()
        return mensagens
    }

    @Test
    fun `toggleFeriadoAtivo reativa feriado inativo via repositorio`() {
        val viewModel = criarViewModel()
        val feriado = Feriado(
            id = 7L,
            nome = "Feriado Teste",
            tipo = TipoFeriado.NACIONAL,
            diaMes = MonthDay.of(11, 15),
            ativo = false
        )

        viewModel.onAction(HistoryAction.AlternarFeriadoAtivo(feriado))
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { feriadoRepository.atualizar(feriado.copy(ativo = true)) }
    }

    @Test
    fun `importarFeriadosNacionais publica mensagem de sucesso e encerra carregamento`() {
        coEvery { importarFeriadosNacionaisUseCase(forcarReimportacao = true) } returns
            ImportarFeriadosNacionaisUseCase.Resultado.Sucesso(
                feriadosImportados = 3,
                feriadosIgnorados = 0,
                anos = listOf(2026)
            )
        val viewModel = criarViewModel()
        viewModel.onAction(HistoryAction.ImportarFeriados)
        assertTrue(viewModel.uiState.value.mostrarDialogoImportacao)

        val mensagens = coletarMensagens(viewModel) {
            viewModel.onAction(HistoryAction.ConfirmarImportacaoFeriados)
        }

        assertEquals(listOf("3 feriados importados"), mensagens)
        assertFalse(viewModel.uiState.value.importacaoEmAndamento)
        assertFalse(viewModel.uiState.value.mostrarDialogoImportacao)
    }

    @Test
    fun `falha ao atualizar feriado mostra texto fixo sem a causa tecnica`() {
        coEvery { feriadoRepository.atualizar(any()) } throws IllegalStateException("db trancado")
        val viewModel = criarViewModel()
        val feriado = Feriado(
            id = 7L, nome = "Feriado Teste", tipo = TipoFeriado.NACIONAL,
            diaMes = MonthDay.of(11, 15), ativo = true
        )

        val mensagens = coletarMensagens(viewModel) {
            viewModel.onAction(HistoryAction.AlternarFeriadoAtivo(feriado))
        }

        assertEquals(listOf("Não foi possível atualizar o feriado. Tente novamente."), mensagens)
    }

    @Test
    fun `importarFeriadosNacionais sem conexao informa o usuario`() {
        coEvery { importarFeriadosNacionaisUseCase(forcarReimportacao = true) } returns
            ImportarFeriadosNacionaisUseCase.Resultado.SemConexao
        val viewModel = criarViewModel()

        val mensagens = coletarMensagens(viewModel) {
            viewModel.onAction(HistoryAction.ConfirmarImportacaoFeriados)
        }

        assertEquals(listOf("Sem conexão com a internet"), mensagens)
    }

    @Test
    fun `importar nao dispara duas vezes enquanto em andamento`() {
        val liberar = CompletableDeferred<Unit>()
        coEvery { importarFeriadosNacionaisUseCase(forcarReimportacao = true) } coAnswers {
            liberar.await()
            ImportarFeriadosNacionaisUseCase.Resultado.Sucesso(0, 0, emptyList())
        }
        val viewModel = criarViewModel()

        viewModel.onAction(HistoryAction.ConfirmarImportacaoFeriados)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.importacaoEmAndamento)
        viewModel.onAction(HistoryAction.ConfirmarImportacaoFeriados)
        liberar.complete(Unit)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { importarFeriadosNacionaisUseCase(forcarReimportacao = true) }
        assertFalse(viewModel.uiState.value.importacaoEmAndamento)
    }

    @Test
    fun `fechar dialogo de importacao esconde o dialogo`() {
        val viewModel = criarViewModel()
        viewModel.onAction(HistoryAction.ImportarFeriados)
        viewModel.onAction(HistoryAction.FecharDialogoImportacao)
        assertFalse(viewModel.uiState.value.mostrarDialogoImportacao)
    }

    @Test
    fun `fab abre menu com Registrar feriado e Registrar ausencia, como o da Home`() {
        assertEquals(
            // Mesmos nomes do speed dial da Home: a tarefa é a mesma, o rótulo não muda por tela.
            setOf("Registrar feriado", "Registrar ausência"),
            OpcaoFabHistory.entries.map { recursosHistorico.getString(it.rotuloRes) }.toSet()
        )
    }

    @Test
    fun `menu da tela oferece Importar feriados, Exportar CSV e Graficos`() {
        val rotulos = acoesMenuHistory(
            res = recursosHistorico,
            visualizacaoCalendario = false, listaForcada = false, hasRegistros = true,
            isExporting = false, onToggleVisualizacao = {}, onIrParaHoje = {},
            onImportarFeriados = {}, onExportar = {}, onNavigateToGraficos = {}
        ).map { it.label }
        assertTrue(rotulos.containsAll(listOf("Importar feriados", "Exportar CSV", "Gráficos")))
    }

    @Test
    fun `importar com erro mostra a mensagem fixa e encerra o carregamento`() {
        val mensagemFixa = "Não foi possível importar os feriados. Verifique a conexão e tente de novo."
        coEvery { importarFeriadosNacionaisUseCase(forcarReimportacao = true) } returns
            ImportarFeriadosNacionaisUseCase.Resultado.Erro(mensagemFixa, java.io.IOException("detalhe técnico"))
        val viewModel = criarViewModel()

        val mensagens = coletarMensagens(viewModel) {
            viewModel.onAction(HistoryAction.ConfirmarImportacaoFeriados)
        }

        assertEquals(listOf(mensagemFixa), mensagens)
        assertFalse(viewModel.uiState.value.importacaoEmAndamento)
    }

    @Test
    fun `falha ao gravar preferencia avisa o usuario e nao derruba o viewModelScope`() {
        coEvery { preferenciasRepository.definirHistoricoVisualizacaoCalendario(any()) } throws
            java.io.IOException("disco cheio")
        val viewModel = criarViewModel()

        val mensagens = coletarMensagens(viewModel) {
            viewModel.onAction(HistoryAction.ToggleVisualizacao)
        }

        assertEquals(listOf("Não foi possível salvar a preferência. Tente novamente."), mensagens)
        // O escopo segue vivo: outra gravação ainda roda.
        viewModel.dispensarDicaArrastarResumo()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { preferenciasRepository.marcarDicaArrastarResumoVista() }
    }
}
