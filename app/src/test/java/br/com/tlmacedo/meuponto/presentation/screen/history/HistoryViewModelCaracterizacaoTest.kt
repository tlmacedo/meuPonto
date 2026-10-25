// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryViewModelCaracterizacaoTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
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
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes de caracterização do [HistoryViewModel] e das regras puras de [HistoryUiState].
 *
 * Servem de rede de proteção para as divisões de arquivo e para a troca do eixo de carga
 * da Onda 1B: descrevem o comportamento ATUAL, sem alterar código de produção.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelCaracterizacaoTest {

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

    private val visualizacaoCalendario = MutableStateFlow(false)

    private val empregoFake = mockk<Emprego>(relaxed = true) {
        every { id } returns 1L
        every { nome } returns "Emprego Teste"
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { obterEmpregoAtivoUseCase.observar() } returns MutableStateFlow(empregoFake)
        every { preferenciasRepository.observarHistoricoVisualizacaoCalendario() } returns visualizacaoCalendario
        every { preferenciasRepository.observarResumoPeriodoItensVisiveis() } returns flowOf(emptySet())
        every { preferenciasRepository.observarResumoPeriodoOrdemItens() } returns flowOf(emptyList())
        every { preferenciasRepository.observarDicaArrastarResumoVista() } returns flowOf(false)
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        every { ausenciaRepository.observarAtivasPorEmprego(any()) } returns flowOf(emptyList())
        every { feriadoRepository.observarTodosAtivos() } returns flowOf(emptyList())
        every { feriadoRepository.observarTodos() } returns flowOf(emptyList())
        every { ajusteSaldoRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        coEvery { versaoJornadaRepository.buscarVigente(any()) } returns null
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
            SavedStateHandle()
        )
        testDispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    // ---------------------------------------------------------------------
    // Filtros
    // ---------------------------------------------------------------------

    @Test
    fun `alterarFiltro marca e desmarca filtros`() {
        val viewModel = criarViewModel()

        viewModel.alterarFiltro(FiltroHistorico.UTEIS)
        assertEquals(setOf(FiltroHistorico.UTEIS), viewModel.uiState.value.filtrosAtivos)

        viewModel.alterarFiltro(FiltroHistorico.COMPLETOS)
        assertEquals(
            setOf(FiltroHistorico.UTEIS, FiltroHistorico.COMPLETOS),
            viewModel.uiState.value.filtrosAtivos
        )

        viewModel.alterarFiltro(FiltroHistorico.UTEIS)
        assertEquals(setOf(FiltroHistorico.COMPLETOS), viewModel.uiState.value.filtrosAtivos)
    }

    @Test
    fun `alterarFiltro recolhe os dias expandidos`() {
        val viewModel = criarViewModel()
        viewModel.toggleDiaExpandido(LocalDate.of(2026, 3, 2))

        viewModel.alterarFiltro(FiltroHistorico.UTEIS)

        assertTrue(viewModel.uiState.value.diasExpandidos.isEmpty())
    }

    @Test
    fun `limparFiltros zera filtros`() {
        val viewModel = criarViewModel()
        viewModel.alterarFiltro(FiltroHistorico.UTEIS)
        viewModel.alterarFiltro(FiltroHistorico.INCOMPLETOS)
        viewModel.toggleDiaExpandido(LocalDate.of(2026, 3, 2))

        viewModel.limparFiltros()

        assertTrue(viewModel.uiState.value.filtrosAtivos.isEmpty())
        assertTrue(viewModel.uiState.value.diasExpandidos.isEmpty())
    }

    // Camadas e filtros num único controle (Onda 1B, Task 7): portados do CalendarioViewModelTest

    @Test
    fun `selecionar Feriados mostra so feriados`() {
        val viewModel = criarViewModel()

        viewModel.alterarFiltro(FiltroHistorico.FERIADOS)

        val estado = viewModel.uiState.value
        assertEquals(setOf(FiltroHistorico.FERIADOS), estado.filtrosAtivos)
        assertEquals(
            listOf(diaFeriado.data),
            estado.copy(diasHistorico = todosOsDias).registrosFiltrados.map { it.data }
        )
    }

    @Test
    fun `desmarcar o unico chip ativo volta para Todos`() {
        val viewModel = criarViewModel()

        viewModel.alterarFiltro(FiltroHistorico.FERIADOS)
        viewModel.alterarFiltro(FiltroHistorico.FERIADOS)

        // Conjunto vazio equivale a "Todos"
        assertTrue(viewModel.uiState.value.filtrosAtivos.isEmpty())
    }

    @Test
    fun `selecionar Todos depois de Feriados volta a mostrar tudo`() {
        val viewModel = criarViewModel()

        viewModel.alterarFiltro(FiltroHistorico.FERIADOS)
        viewModel.alterarFiltro(FiltroHistorico.TODOS)

        val estado = viewModel.uiState.value
        assertTrue(estado.filtrosAtivos.isEmpty())
        assertEquals(
            todosOsDias.map { it.data },
            estado.copy(diasHistorico = todosOsDias).registrosFiltrados.map { it.data }
        )
    }

    @Test
    fun `opcoes de filtro expoem Feriados e Ausencias entre os principais`() {
        val principais = FiltroHistorico.principais
        assertTrue(FiltroHistorico.UTEIS in principais)
        assertTrue(FiltroHistorico.FERIADOS in principais)
        assertTrue(FiltroHistorico.QUALQUER_AUSENCIA in principais)
    }

    // ---------------------------------------------------------------------
    // Dias expandidos
    // ---------------------------------------------------------------------

    @Test
    fun `toggleDiaExpandido alterna a lista de dias expandidos`() {
        val viewModel = criarViewModel()
        val d1 = LocalDate.of(2026, 3, 2)
        val d2 = LocalDate.of(2026, 3, 3)

        viewModel.toggleDiaExpandido(d1)
        viewModel.toggleDiaExpandido(d2)
        assertEquals(listOf(d1, d2), viewModel.uiState.value.diasExpandidos)

        viewModel.toggleDiaExpandido(d1)
        assertEquals(listOf(d2), viewModel.uiState.value.diasExpandidos)
    }

    @Test
    fun `toggleDiaExpandido mantem no maximo quatro dias descartando o mais antigo`() {
        val viewModel = criarViewModel()
        val dias = (2..6).map { LocalDate.of(2026, 3, it) }

        dias.forEach { viewModel.toggleDiaExpandido(it) }

        assertEquals(dias.drop(1), viewModel.uiState.value.diasExpandidos)
    }

    // ---------------------------------------------------------------------
    // Visualização (lista x calendário)
    // ---------------------------------------------------------------------

    @Test
    fun `toggleVisualizacao grava a preferencia de visualizacao`() {
        val viewModel = criarViewModel()
        assertFalse(viewModel.uiState.value.visualizacaoCalendario)
        viewModel.toggleDiaExpandido(LocalDate.of(2026, 3, 2))

        viewModel.toggleVisualizacao()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.visualizacaoCalendario)
        assertTrue(viewModel.uiState.value.diasExpandidos.isEmpty())
        coVerify(exactly = 1) { preferenciasRepository.definirHistoricoVisualizacaoCalendario(true) }

        viewModel.toggleVisualizacao()
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.visualizacaoCalendario)
        coVerify(exactly = 1) { preferenciasRepository.definirHistoricoVisualizacaoCalendario(false) }
    }

    @Test
    fun `observa a preferencia de visualizacao ao iniciar`() {
        visualizacaoCalendario.value = true

        val viewModel = criarViewModel()

        assertTrue(viewModel.uiState.value.visualizacaoCalendario)

        visualizacaoCalendario.value = false
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.visualizacaoCalendario)
    }

    // ---------------------------------------------------------------------
    // Resumo do período: configuração persistida
    // ---------------------------------------------------------------------

    @Test
    fun `salvarResumoPeriodoConfiguracao grava as preferencias com ordem normalizada`() {
        val viewModel = criarViewModel()
        val itens = setOf(ResumoPeriodoCardItem.SALDO, ResumoPeriodoCardItem.TRABALHADO)
        // Ordem com repetição e incompleta: deve ser deduplicada e completada com os demais itens.
        val ordem = listOf(
            ResumoPeriodoCardItem.SALDO,
            ResumoPeriodoCardItem.SALDO,
            ResumoPeriodoCardItem.TRABALHADO
        )
        val ordemEsperada = listOf(ResumoPeriodoCardItem.SALDO, ResumoPeriodoCardItem.TRABALHADO) +
            ResumoPeriodoCardItem.entries.filter {
                it != ResumoPeriodoCardItem.SALDO && it != ResumoPeriodoCardItem.TRABALHADO
            }

        viewModel.salvarResumoPeriodoConfiguracao(itens, ordem)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(itens, viewModel.uiState.value.resumoPeriodoItensVisiveis)
        assertEquals(ordemEsperada, viewModel.uiState.value.resumoPeriodoOrdemItens)
        coVerify(exactly = 1) {
            preferenciasRepository.definirResumoPeriodoItensVisiveis(setOf("SALDO", "TRABALHADO"))
        }
        coVerify(exactly = 1) {
            preferenciasRepository.definirResumoPeriodoOrdemItens(ordemEsperada.map { it.name })
        }
    }

    @Test
    fun `salvarResumoPeriodoConfiguracao com itens vazios mostra erro e nao grava`() {
        val viewModel = criarViewModel()

        viewModel.salvarResumoPeriodoConfiguracao(emptySet(), ResumoPeriodoCardItem.entries)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Mantenha ao menos um indicador visível.", viewModel.uiState.value.errorMessage)
        coVerify(exactly = 0) { preferenciasRepository.definirResumoPeriodoItensVisiveis(any()) }
        coVerify(exactly = 0) { preferenciasRepository.definirResumoPeriodoOrdemItens(any()) }
    }

    // ---------------------------------------------------------------------
    // Exportação CSV
    // ---------------------------------------------------------------------

    // Alterado de propósito na Onda 1B (Task 6): eixo por janela de meses / mês de RH
    @Test
    fun `exportarParaCsv publica csvParaExportar e limparCsvExportado zera`() {
        val viewModel = criarViewModel()
        // O botão Exportar agora exporta o mês de RH visível (a exportação por período vai para os Relatórios).
        val periodo = viewModel.uiState.value.mesRhVisivel
        val resumoDominio = mockk<GerarResumoPeriodoUseCase.ResumoPeriodo>(relaxed = true)
        coEvery {
            gerarResumoPeriodoUseCase(1L, periodo.dataInicio, periodo.dataFim, any())
        } returns resumoDominio
        every { exportarRelatorioCsvUseCase(resumoDominio) } returns "data;saldo\n2026-03-02;30"

        viewModel.exportarParaCsv()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("data;saldo\n2026-03-02;30", viewModel.uiState.value.csvParaExportar)
        assertFalse(viewModel.uiState.value.isExporting)
        verify(exactly = 1) { exportarRelatorioCsvUseCase(resumoDominio) }

        viewModel.limparCsvExportado()

        assertNull(viewModel.uiState.value.csvParaExportar)
    }

    @Test
    fun `exportarParaCsv com falha no caso de uso publica mensagem de erro`() {
        val viewModel = criarViewModel()
        coEvery {
            gerarResumoPeriodoUseCase(any(), any(), any(), any())
        } throws IllegalStateException("boom")

        viewModel.exportarParaCsv()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Erro ao gerar CSV: boom", viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.csvParaExportar)
        assertFalse(viewModel.uiState.value.isExporting)
    }

    // ---------------------------------------------------------------------
    // Saldo acumulado (HistoryUiState puro)
    // ---------------------------------------------------------------------

    @Test
    fun `saldoAcumuladoAte devolve saldo inicial quando o dia nao esta no mapa`() {
        val d1 = LocalDate.of(2026, 3, 2)
        val state = HistoryUiState(
            saldoInicialPeriodo = 75,
            saldosAcumuladosPorDia = mapOf(d1 to 150)
        )

        assertEquals(150, state.saldoAcumuladoAte(d1))
        assertEquals(75, state.saldoAcumuladoAte(LocalDate.of(2026, 3, 3)))
    }

    // ---------------------------------------------------------------------
    // registrosFiltrados (HistoryUiState puro)
    // ---------------------------------------------------------------------

    private val segunda = LocalDate.of(2026, 3, 2)
    private val horarioUtil = HorarioDiaSemana(
        empregoId = 1L,
        diaSemana = DiaSemana.SEGUNDA,
        cargaHorariaMinutos = 480
    )

    private fun ponto(data: LocalDate, hora: LocalTime) = Ponto(
        empregoId = 1L,
        dataHora = LocalDateTime.of(data, hora),
        horaConsiderada = hora
    )

    private fun pontosCompletos(data: LocalDate) = listOf(
        ponto(data, LocalTime.of(8, 0)),
        ponto(data, LocalTime.of(12, 0)),
        ponto(data, LocalTime.of(13, 0)),
        ponto(data, LocalTime.of(17, 0))
    )

    /** Dia útil sem nenhum ponto: útil e incompleto. */
    private val diaUtilSemPonto = InfoDiaHistorico(
        ResumoDiaCompleto(
            data = segunda,
            resumoDia = ResumoDia(data = segunda),
            horarioDiaSemana = horarioUtil
        )
    )

    /** Dia útil com 4 pontos (8h trabalhadas) e saldo zero: útil, completo, sem problema. */
    private val diaCompleto = InfoDiaHistorico(
        ResumoDiaCompleto(
            data = segunda.plusDays(1),
            resumoDia = ResumoDia(data = segunda.plusDays(1)),
            pontos = pontosCompletos(segunda.plusDays(1)),
            horarioDiaSemana = horarioUtil
        )
    )

    /** Dia com 4 pontos e saldo negativo (-60): problema, e não conta como completo. */
    private val diaComProblema = InfoDiaHistorico(
        ResumoDiaCompleto(
            data = segunda.plusDays(2),
            resumoDia = ResumoDia(
                data = segunda.plusDays(2),
                entrada = LocalTime.of(8, 0),
                saidaAlmoco = LocalTime.of(12, 0),
                voltaAlmoco = LocalTime.of(13, 0),
                saida = LocalTime.of(16, 0),
                jornadaPrevistaMinutos = 480
            ),
            pontos = pontosCompletos(segunda.plusDays(2)).take(3),
            horarioDiaSemana = horarioUtil
        )
    )

    /** Feriado (sem horário de jornada): não é dia útil nem incompleto. */
    private val diaFeriado = InfoDiaHistorico(
        ResumoDiaCompleto(
            data = segunda.plusDays(3),
            resumoDia = ResumoDia(data = segunda.plusDays(3)),
            feriado = Feriado(
                nome = "Feriado de teste",
                tipo = br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado.NACIONAL
            )
        )
    )

    /** Dia com uma ausência qualquer registrada. */
    private val diaComAusencia = InfoDiaHistorico(
        ResumoDiaCompleto(
            data = segunda.plusDays(4),
            resumoDia = ResumoDia(data = segunda.plusDays(4)),
            ausencias = listOf(mockk<Ausencia>(relaxed = true))
        )
    )

    private val todosOsDias = listOf(
        diaUtilSemPonto, diaCompleto, diaComProblema, diaFeriado, diaComAusencia
    )

    private fun estadoComFiltro(vararg filtros: FiltroHistorico) = HistoryUiState(
        visualizacaoCalendario = true,
        diasHistorico = todosOsDias,
        filtrosAtivos = filtros.toSet()
    )

    private fun datasFiltradas(vararg filtros: FiltroHistorico): List<LocalDate> =
        estadoComFiltro(*filtros).registrosFiltrados.map { it.data }

    @Test
    fun `registrosFiltrados sem filtro devolve todos os dias`() {
        assertEquals(todosOsDias.map { it.data }, datasFiltradas())
    }

    @Test
    fun `registrosFiltrados TODOS devolve todos os dias`() {
        assertEquals(todosOsDias.map { it.data }, datasFiltradas(FiltroHistorico.TODOS))
    }

    @Test
    fun `registrosFiltrados UTEIS devolve so dias com jornada sem feriado`() {
        assertEquals(
            listOf(diaUtilSemPonto.data, diaCompleto.data, diaComProblema.data),
            datasFiltradas(FiltroHistorico.UTEIS)
        )
    }

    @Test
    fun `registrosFiltrados COMPLETOS devolve so dias com quatro pontos e sem problema`() {
        assertEquals(listOf(diaCompleto.data), datasFiltradas(FiltroHistorico.COMPLETOS))
    }

    @Test
    fun `registrosFiltrados INCOMPLETOS devolve dias uteis passados sem ponto ou com menos de 6h`() {
        assertEquals(
            listOf(diaUtilSemPonto.data, diaComProblema.data),
            datasFiltradas(FiltroHistorico.INCOMPLETOS)
        )
    }

    @Test
    fun `registrosFiltrados COM_PROBLEMAS devolve so dias com status negativo ou falta`() {
        assertEquals(listOf(diaComProblema.data), datasFiltradas(FiltroHistorico.COM_PROBLEMAS))
    }

    @Test
    fun `registrosFiltrados FERIADOS devolve so dias com feriado`() {
        assertEquals(listOf(diaFeriado.data), datasFiltradas(FiltroHistorico.FERIADOS))
    }

    @Test
    fun `registrosFiltrados QUALQUER_AUSENCIA devolve so dias com ausencia`() {
        assertEquals(listOf(diaComAusencia.data), datasFiltradas(FiltroHistorico.QUALQUER_AUSENCIA))
    }

    @Test
    fun `registrosFiltrados combina filtros em uniao`() {
        assertEquals(
            listOf(diaFeriado.data, diaComAusencia.data),
            datasFiltradas(FiltroHistorico.FERIADOS, FiltroHistorico.QUALQUER_AUSENCIA)
        )
    }

    // Alterado de propósito na Onda 1B (Task 6): eixo por janela de meses / mês de RH
    @Test
    fun `registrosFiltrados nao restringe por periodo nem na lista nem no calendario`() {
        val naLista = HistoryUiState(
            visualizacaoCalendario = false,
            diasHistorico = todosOsDias
        )
        val noCalendario = naLista.copy(visualizacaoCalendario = true)

        // A janela contínua de meses já delimita o que é carregado; a lista mostra todos os dias.
        assertEquals(todosOsDias.map { it.data }, naLista.registrosFiltrados.map { it.data })
        assertEquals(todosOsDias.map { it.data }, noCalendario.registrosFiltrados.map { it.data })
    }

    // ---------------------------------------------------------------------
    // Visão inicial e queda automática para Lista (Task 8)
    // ---------------------------------------------------------------------

    @Test
    fun `primeira leitura sem preferencia salva abre no calendario`() {
        // Sem preferência salva o repositório entrega o padrão (true = calendário).
        every { preferenciasRepository.observarHistoricoVisualizacaoCalendario() } returns flowOf(true)

        val viewModel = criarViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.visualizacaoCalendario)
    }

    @Test
    fun `abrir o historico nao grava a preferencia de visualizacao`() {
        criarViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        // A queda automática para Lista é só de apresentação: nada é gravado na abertura.
        coVerify(exactly = 0) { preferenciasRepository.definirHistoricoVisualizacaoCalendario(any()) }
    }
}
