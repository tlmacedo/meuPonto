package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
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
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * Desempenho do saldo inicial da carga por janela de meses (Onda 1B, Task 11a, Ruling 11).
 *
 * Conta as chamadas ao banco histórico (`calcularBancoHistoricoAteData`): cada saldo inicial por
 * mês é cacheado e reaproveitado, o salto para mês distante reposiciona a janela e a edição de um
 * ponto com a tela aberta invalida o cache.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelDesempenhoTest {

    private val testDispatcher = StandardTestDispatcher()

    private val pontoRepository = mockk<PontoRepository>(relaxed = true)
    private val ausenciaRepository = mockk<AusenciaRepository>(relaxed = true)
    private val feriadoRepository = mockk<FeriadoRepository>(relaxed = true)
    private val versaoJornadaRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    private val horarioDiaSemanaRepository = mockk<HorarioDiaSemanaRepository>(relaxed = true)
    private val configuracaoEmpregoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    private val montarDiasMock = mockk<MontarDiasHistoricoUseCase>(relaxed = true)
    private val calcularBancoHorasUseCase = mockk<CalcularBancoHorasUseCase>(relaxed = true)
    private val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>(relaxed = true)
    private val ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    private val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    private val gerarResumoPeriodoUseCase = mockk<GerarResumoPeriodoUseCase>(relaxed = true)
    private val exportarRelatorioCsvUseCase = mockk<ExportarRelatorioCsvUseCase>(relaxed = true)
    private val resolverFotoPontoUseCase = mockk<ResolverFotoPontoUseCase>(relaxed = true)
    private val obterResumoDiaCompletoUseCase = mockk<ObterResumoDiaCompletoUseCase>(relaxed = true)
    private val validarIntegridadeDiaUseCase = mockk<ValidarIntegridadeDiaUseCase>(relaxed = true)

    private val hoje = LocalDate.now()
    private val mesAtual = YearMonth.from(hoje)

    private val empregoFake = mockk<Emprego>(relaxed = true) {
        every { id } returns 1L
        every { nome } returns "Emprego Teste"
        every { dataInicioTrabalho } returns null
    }

    private val resultadoVazio = ResultadoDiasHistorico(
        diasHistorico = emptyList(),
        saldosAcumulados = emptyMap(),
        resumoPeriodo = ResumoPeriodo(),
        todasAusencias = emptyList(),
        todosFeriados = emptyList()
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { obterEmpregoAtivoUseCase.observar() } returns MutableStateFlow(empregoFake)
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

    private fun criarViewModel(montarDias: MontarDiasHistoricoUseCase = montarDiasMock): HistoryViewModel {
        val viewModel = HistoryViewModel(
        contextoDeTeste(),
            pontoRepository,
            ausenciaRepository,
            feriadoRepository,
            versaoJornadaRepository,
            configuracaoEmpregoRepository,
            montarDias,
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

    private fun avancar() = testDispatcher.scheduler.advanceUntilIdle()

    private var chamadasBanco = 0

    private fun contarChamadasDoBanco(valor: () -> Int = { 0 }) {
        chamadasBanco = 0
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } answers {
            chamadasBanco++
            valor()
        }
    }

    @Test
    fun `abertura faz no maximo quatro calculos de saldo inicial`() {
        contarChamadasDoBanco()

        criarViewModel()

        assertTrue("chamadas na abertura: $chamadasBanco", chamadasBanco in 1..4)
    }

    @Test
    fun `carregarMesAnterior faz no maximo um calculo novo`() {
        contarChamadasDoBanco()
        val viewModel = criarViewModel()
        val antes = chamadasBanco

        viewModel.carregarMesAnterior()
        avancar()

        assertTrue("chamadas novas: ${chamadasBanco - antes}", chamadasBanco - antes in 1..1)
    }

    @Test
    fun `rolar varios meses para tras custa um calculo por mes e nao cresce com o quadrado`() {
        contarChamadasDoBanco()
        val viewModel = criarViewModel()
        val antes = chamadasBanco

        repeat(6) { viewModel.carregarMesAnterior(); avancar() }

        assertTrue("chamadas novas: ${chamadasBanco - antes}", chamadasBanco - antes <= 6)
    }

    @Test
    fun `irParaMes quatro anos para tras reposiciona a janela e faz no maximo quatro calculos`() {
        contarChamadasDoBanco()
        val viewModel = criarViewModel()
        val antes = chamadasBanco
        val alvo = mesAtual.minusYears(4)

        viewModel.irParaMes(alvo.year, alvo.monthValue)
        avancar()

        assertTrue("chamadas novas: ${chamadasBanco - antes}", chamadasBanco - antes <= 4)
        val estado = viewModel.uiState.value
        assertTrue(alvo in estado.mesesCarregados)
        assertTrue("janela: ${estado.mesesCarregados.size} meses", estado.mesesCarregados.size <= 3)
        assertEquals(alvo, YearMonth.from(estado.diaVisivel))
    }

    @Test
    fun `irParaMes proximo mantem o comportamento de ampliar a janela`() {
        contarChamadasDoBanco()
        val viewModel = criarViewModel()
        val alvo = mesAtual.minusMonths(4)

        viewModel.irParaMes(alvo.year, alvo.monthValue)
        avancar()

        assertEquals(alvo, viewModel.uiState.value.janelaPedida.maisAntigo)
        assertEquals(mesAtual, viewModel.uiState.value.janelaPedida.maisRecente)
    }

    @Test
    fun `editar um ponto com a tela aberta atualiza os saldos iniciais dos meses`() {
        var saldoDoBanco = 100
        contarChamadasDoBanco { saldoDoBanco }
        val pontos = MutableStateFlow(emptyList<Ponto>())
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns pontos
        every { pontoRepository.observarPorEmprego(any()) } returns pontos
        criarViewModel()
        coVerify {
            montarDiasMock(
                empregoId = any(), emprego = any(), configuracaoEmprego = any(), dataInicio = any(),
                dataFim = any(), periodosSelecionados = any(), pontos = any(), ausencias = any(),
                feriados = any(), ajustes = any(), saldoInicialPeriodo = 100, saldoInicialCalendario = 100
            )
        }

        // O banco muda porque um ponto de um mês anterior foi editado.
        saldoDoBanco = 555
        pontos.value = listOf(
            Ponto(
                empregoId = 1L,
                dataHora = LocalDateTime.of(mesAtual.minusMonths(2).atDay(5), LocalTime.of(8, 0)),
                horaConsiderada = LocalTime.of(8, 0)
            )
        )
        avancar()

        (0L..2L).map { mesAtual.minusMonths(it) }.forEach { mes ->
            coVerify {
                montarDiasMock(
                    empregoId = any(), emprego = any(), configuracaoEmprego = any(),
                    dataInicio = mes.atDay(1), dataFim = mes.atEndOfMonth(),
                    periodosSelecionados = any(), pontos = any(), ausencias = any(), feriados = any(),
                    ajustes = any(), saldoInicialPeriodo = 555, saldoInicialCalendario = 555
                )
            }
        }
    }

    @Test
    fun `reemissao com o mesmo conteudo nao refaz os calculos`() {
        contarChamadasDoBanco()
        val pontos = MutableStateFlow(emptyList<Ponto>())
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns pontos
        every { pontoRepository.observarPorEmprego(any()) } returns pontos
        criarViewModel()
        val antes = chamadasBanco

        pontos.value = emptyList()
        avancar()

        assertEquals(antes, chamadasBanco)
    }
}
