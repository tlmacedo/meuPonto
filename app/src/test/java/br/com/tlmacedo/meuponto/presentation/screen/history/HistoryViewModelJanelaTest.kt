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
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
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
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * Carga contínua do Histórico por janela de meses (Onda 1B, Task 6).
 *
 * Garante que a troca do eixo de carga (de períodos selecionados para janela de meses) não altera
 * o cálculo: o saldo por dia continua vindo de [MontarDiasHistoricoUseCase] com
 * `saldoInicialCalendario = calcularSaldoInicialDoPeriodo(1º dia da janela)`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(Parameterized::class)
class HistoryViewModelJanelaTest(private val hoje: LocalDate) {

    companion object {
        /** Dia do mês antes e depois do dia 11 (início do mês de RH dos testes): ambos devem passar. */
        @JvmStatic
        @Parameterized.Parameters(name = "hoje={0}")
        fun dias(): List<LocalDate> = listOf(LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 20))
    }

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

    private val relogio = relogioFixoEm(hoje)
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
            SavedStateHandle(),
            relogio
        )
        testDispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    private fun avancar() = testDispatcher.scheduler.advanceUntilIdle()

    @Test
    fun `janela inicial vai de dois meses atras ate o mes do dia atual`() {
        val viewModel = criarViewModel()

        val estado = viewModel.uiState.value
        assertEquals(mesAtual.minusMonths(2), estado.janelaPedida.maisAntigo)
        assertEquals(mesAtual, estado.janelaPedida.maisRecente)
        assertEquals(hoje, estado.diaVisivel)
        coVerify {
            pontoRepository.observarPorEmpregoEPeriodo(
                1L, mesAtual.minusMonths(2).atDay(1), mesAtual.atEndOfMonth()
            )
        }
    }

    // Alterado na correção do saldo por mês: cada mês civil da janela parte do saldo da véspera do seu dia 1.
    @Test
    fun `cada mes da janela parte do saldo da vespera do seu primeiro dia`() {
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } returns 777
        criarViewModel()

        (0L..2L).map { mesAtual.minusMonths(it) }.forEach { mes ->
            val inicio = mes.atDay(1)
            coVerify {
                calcularBancoHorasUseCase.calcularBancoHistoricoAteData(1L, inicio.minusDays(1))
                montarDiasMock(
                    empregoId = 1L,
                    emprego = any(),
                    configuracaoEmprego = any(),
                    dataInicio = inicio,
                    dataFim = mes.atEndOfMonth(),
                    periodosSelecionados = any(),
                    pontos = any(),
                    ausencias = any(),
                    feriados = any(),
                    ajustes = any(),
                    saldoInicialPeriodo = 777,
                    saldoInicialCalendario = 777
                )
            }
        }
    }

    @Test
    fun `carregarMesAnterior amplia a janela em um mes e relê os pontos do novo intervalo`() {
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } returns 5
        val viewModel = criarViewModel()

        viewModel.carregarMesAnterior()
        avancar()

        val novoAntigo = mesAtual.minusMonths(3)
        assertEquals(novoAntigo, viewModel.uiState.value.janelaPedida.maisAntigo)
        assertEquals(mesAtual, viewModel.uiState.value.janelaPedida.maisRecente)
        coVerify {
            pontoRepository.observarPorEmpregoEPeriodo(1L, novoAntigo.atDay(1), mesAtual.atEndOfMonth())
            calcularBancoHorasUseCase.calcularBancoHistoricoAteData(1L, novoAntigo.atDay(1).minusDays(1))
        }
    }

    @Test
    fun `carregarProximoMes avanca um mes por vez e para em um ano a frente`() {
        val viewModel = criarViewModel()

        viewModel.carregarProximoMes()
        avancar()
        assertEquals(mesAtual.plusMonths(1), viewModel.uiState.value.janelaPedida.maisRecente)

        repeat(30) { viewModel.carregarProximoMes() }
        avancar()

        assertEquals(mesAtual.plusYears(1), viewModel.uiState.value.janelaPedida.maisRecente)
        assertTrue(!viewModel.uiState.value.podeAvancarMes(hoje))
    }

    @Test
    fun `definirDiaVisivel atualiza o mes de RH visivel e recalcula o resumo so quando o mes muda`() {
        coEvery { versaoJornadaRepository.buscarVigente(any()) } returns
            mockk<VersaoJornada>(relaxed = true) { every { diaInicioFechamentoRH } returns 11 }
        val viewModel = criarViewModel()
        val antes = viewModel.uiState.value.mesRhVisivel
        assertEquals(mesRhDoDia(hoje, 11), antes)

        val outroDia = antes.dataInicio.minusDays(3)
        viewModel.definirDiaVisivel(outroDia)
        avancar()

        assertEquals(outroDia, viewModel.uiState.value.diaVisivel)
        assertEquals(mesRhDoDia(outroDia, 11), viewModel.uiState.value.mesRhVisivel)
        // O resumo foi pedido para o intervalo do novo mês de RH.
        val novo = mesRhDoDia(outroDia, 11)
        coVerify { pontoRepository.observarPorEmpregoEPeriodo(1L, novo.dataInicio, novo.dataFim) }
    }

    @Test
    fun `irParaMes amplia a janela ate o mes pedido e irParaHoje volta ao dia atual`() {
        val viewModel = criarViewModel()
        val alvo = mesAtual.minusMonths(6)

        viewModel.irParaMes(alvo.year, alvo.monthValue)
        avancar()

        assertEquals(alvo, viewModel.uiState.value.janelaPedida.maisAntigo)
        assertEquals(mesAtual, viewModel.uiState.value.janelaPedida.maisRecente)
        assertEquals(alvo, YearMonth.from(viewModel.uiState.value.diaVisivel))

        viewModel.irParaHoje()
        avancar()

        assertEquals(hoje, viewModel.uiState.value.diaVisivel)
    }

    // ---------------------------------------------------------------------------------------------
    // Comparação com o caminho antigo (um período = um mês civil): mesmo saldo por dia
    // ---------------------------------------------------------------------------------------------

    private fun ponto(data: LocalDate, hora: LocalTime) = Ponto(
        empregoId = 1L,
        dataHora = LocalDateTime.of(data, hora),
        horaConsiderada = hora
    )

    /**
     * Dia útil com carga de 8h e saldo que varia com o dia (0, +60 ou -60), para o saldo acumulado
     * não ser constante. O saldo vem do ResumoDiaCompleto real, igual nos dois caminhos.
     */
    private fun resumoFalso(data: LocalDate): ResumoDiaCompleto {
        val diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek)
        val util = diaSemana != DiaSemana.SABADO && diaSemana != DiaSemana.DOMINGO
        val saida = when (data.dayOfMonth % 3) {
            0 -> LocalTime.of(18, 0)
            1 -> LocalTime.of(16, 0)
            else -> LocalTime.of(17, 0)
        }
        val pontos = if (util && !data.isAfter(hoje)) {
            listOf(
                ponto(data, LocalTime.of(8, 0)), ponto(data, LocalTime.of(12, 0)),
                ponto(data, LocalTime.of(13, 0)), ponto(data, saida)
            )
        } else emptyList()
        return ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(data = data),
            pontos = pontos,
            horarioDiaSemana = if (util) {
                HorarioDiaSemana(empregoId = 1L, diaSemana = diaSemana, cargaHorariaMinutos = 480)
            } else null
        )
    }

    @Test
    fun `saldo por dia da janela e igual ao do caminho antigo para um mes comum`() = runTest {
        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(), pontos = any(), ausencias = any(), feriados = any(), horarioDia = any(),
                cargaHorariaBasePadrao = any(), acrescimoPontes = any(), toleranciaIntervaloGlobal = any()
            )
        } answers { resumoFalso(firstArg()) }
        val usecaseReal = MontarDiasHistoricoUseCase(
            versaoJornadaRepository, horarioDiaSemanaRepository,
            obterResumoDiaCompletoUseCase, validarIntegridadeDiaUseCase,
            pontoRepository, mockk<JustificativaDiaRepository>(relaxed = true)
        )
        // Banco "real" consistente com a soma dos saldos diários desde uma data fixa (até hoje).
        val origem = mesAtual.minusMonths(8).atDay(1)
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } answers {
            val ate = minOf(secondArg<LocalDate>(), hoje)
            generateSequence(origem) { it.plusDays(1) }
                .takeWhile { !it.isAfter(ate) }
                .sumOf { resumoFalso(it).saldoDiaMinutos }
        }

        val viewModel = criarViewModel(usecaseReal)

        // Caminho antigo: um período (mês civil atual), saldo inicial na véspera do 1º dia do mês.
        val inicioMes = mesAtual.atDay(1)
        val saldoInicialAntigo = HistorySaldoCalculador(calcularBancoHorasUseCase) { hoje }
            .calcularSaldoInicialDoPeriodo(1L, inicioMes)
        val antigo = usecaseReal(
            empregoId = 1L, emprego = empregoFake, configuracaoEmprego = null,
            dataInicio = inicioMes, dataFim = mesAtual.atEndOfMonth(),
            periodosSelecionados = listOf(PeriodoHistorico.fromMesCalendario(hoje)),
            pontos = emptyList(), ausencias = emptyList(), feriados = emptyList(), ajustes = emptyList(),
            saldoInicialPeriodo = saldoInicialAntigo, saldoInicialCalendario = saldoInicialAntigo
        )

        val novo = viewModel.uiState.value.saldosAcumuladosPorDia
        assertTrue(antigo.saldosAcumulados.isNotEmpty())
        // Garante que o fixture não é trivial (saldos zerados dariam igualdade vazia).
        assertTrue(antigo.saldosAcumulados.values.distinct().size > 1)
        antigo.saldosAcumulados.forEach { (dia, saldo) ->
            assertEquals("saldo do dia $dia", saldo, novo[dia])
        }
        // A janela cobre os meses anteriores também.
        assertTrue(novo.containsKey(mesAtual.minusMonths(2).atDay(1)))
    }

    @Test
    fun `cabecalho com dia de inicio 11 e ajustes compara antigo e novo campo a campo`() = runTest {
        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(), pontos = any(), ausencias = any(), feriados = any(), horarioDia = any(),
                cargaHorariaBasePadrao = any(), acrescimoPontes = any(), toleranciaIntervaloGlobal = any()
            )
        } answers { resumoFalso(firstArg()) }
        val usecaseReal = MontarDiasHistoricoUseCase(
            versaoJornadaRepository, horarioDiaSemanaRepository,
            obterResumoDiaCompletoUseCase, validarIntegridadeDiaUseCase,
            pontoRepository, mockk<JustificativaDiaRepository>(relaxed = true)
        )
        val origem = mesAtual.minusMonths(8).atDay(1)
        // O banco real inclui os ajustes de saldo; o mock também, senão o saldo inicial de um mês
        // posterior ao ajuste divergiria do acumulado contínuo quando hoje cai antes do dia 11.
        var ajustesDoBanco = emptyList<AjusteSaldo>()
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } answers {
            val ate = minOf(secondArg<LocalDate>(), hoje)
            generateSequence(origem) { it.plusDays(1) }
                .takeWhile { !it.isAfter(ate) }
                .sumOf { resumoFalso(it).saldoDiaMinutos } +
                ajustesDoBanco.filter { !it.data.isAfter(ate) }.sumOf { it.minutos }
        }
        coEvery { versaoJornadaRepository.buscarVigente(any()) } returns
            mockk<VersaoJornada>(relaxed = true) { every { diaInicioFechamentoRH } returns 11 }

        val mesRh = mesRhDoDia(hoje, 11)
        // Um ajuste ANTES do mês de RH (mesmo mês civil do início) e outro DENTRO dele.
        val fora = AjusteSaldo(empregoId = 1L, data = mesRh.dataInicio.minusDays(3), minutos = 90, justificativa = "fora")
        val dentro = AjusteSaldo(empregoId = 1L, data = mesRh.dataInicio, minutos = 30, justificativa = "dentro")
        every { ajusteSaldoRepository.observarPorEmprego(any()) } returns flowOf(listOf(fora, dentro))
        ajustesDoBanco = listOf(fora, dentro)

        val viewModel = criarViewModel(usecaseReal)
        val novo = viewModel.uiState.value

        // Caminho antigo: calendário = meses civis inteiros do período; período = mês de RH.
        val inicioCal = mesRh.dataInicio.withDayOfMonth(1)
        val fimCal = mesRh.dataFim.let { it.withDayOfMonth(it.lengthOfMonth()) }
        val calc = HistorySaldoCalculador(calcularBancoHorasUseCase) { hoje }
        val saldoIniPeriodo = calc.calcularSaldoInicialDoPeriodo(1L, mesRh.dataInicio)
        val saldoIniCal = calc.calcularSaldoInicialDoPeriodo(1L, inicioCal)
        val antigo = usecaseReal(
            empregoId = 1L, emprego = empregoFake, configuracaoEmprego = null,
            dataInicio = inicioCal, dataFim = fimCal, periodosSelecionados = listOf(mesRh),
            pontos = emptyList(), ausencias = emptyList(), feriados = emptyList(),
            ajustes = listOf(fora, dentro),
            saldoInicialPeriodo = saldoIniPeriodo, saldoInicialCalendario = saldoIniCal
        )
        val a = antigo.resumoPeriodo
        val n = novo.resumoPeriodo
        val antigoAcumuladoTotal = saldoIniPeriodo + a.saldoPeriodoMinutos
        println("COMPARACAO mesRh=$mesRh")
        println("COMPARACAO totalDiasPeriodo antigo=${a.totalDiasPeriodo} novo=${n.totalDiasPeriodo}")
        println("COMPARACAO totalAjustesMinutos antigo=${a.totalAjustesMinutos} novo=${n.totalAjustesMinutos}")
        println("COMPARACAO saldoPeriodoMinutos antigo=${a.saldoPeriodoMinutos} novo=${n.saldoPeriodoMinutos}")
        println("COMPARACAO eventosSaldo antigo=${a.eventosSaldo.size} novo=${n.eventosSaldo.size}")
        println("COMPARACAO saldoInicialPeriodo antigo=$saldoIniPeriodo novo=${novo.saldoInicialPeriodo}")
        println("COMPARACAO saldoAcumuladoTotal antigo=$antigoAcumuladoTotal novo=${novo.saldoAcumuladoTotal}")
        // Lista todos os campos do ResumoPeriodo que diferem entre os dois caminhos.
        val diferentes = ResumoPeriodo::class.java.declaredFields
            .filter { !it.isSynthetic && !java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .filter { f -> f.isAccessible = true; f.get(a) != f.get(n) }
            .map { it.name }
        println("COMPARACAO campos que diferem: $diferentes")
        assertEquals(listOf("totalAjustesMinutos"), diferentes)

        assertEquals(saldoIniPeriodo, novo.saldoInicialPeriodo)
        // Saldo por dia da janela nos dias do mês de RH que também estão no calendário antigo.
        antigo.saldosAcumulados.filterKeys { it >= mesRh.dataInicio && it <= minOf(mesRh.dataFim, mesAtual.atEndOfMonth()) }
            .forEach { (dia, saldo) -> assertEquals("saldo do dia $dia", saldo, novo.saldosAcumuladosPorDia[dia]) }

        // Exportação: os dias do passe do mês de RH cobrem o mês inteiro; não cai no caso de uso.
        viewModel.exportarParaCsv()
        avancar()
        coVerify(exactly = 0) { gerarResumoPeriodoUseCase(any(), any(), any(), any()) }
    }

    // ---------------------------------------------------------------------------------------------
    // Saldo por dia não depende do início da janela (zeramento de ciclo e emprego sem banco)
    // ---------------------------------------------------------------------------------------------

    private fun prepararUseCaseReal(): MontarDiasHistoricoUseCase {
        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(), pontos = any(), ausencias = any(), feriados = any(), horarioDia = any(),
                cargaHorariaBasePadrao = any(), acrescimoPontes = any(), toleranciaIntervaloGlobal = any()
            )
        } answers { resumoFalso(firstArg()) }
        return MontarDiasHistoricoUseCase(
            versaoJornadaRepository, horarioDiaSemanaRepository,
            obterResumoDiaCompletoUseCase, validarIntegridadeDiaUseCase,
            pontoRepository, mockk<JustificativaDiaRepository>(relaxed = true)
        )
    }

    /** Dia de teste já ocorrido neste mês (o dia 20 ou hoje, o que vier antes). */
    private fun diaDoMes(): LocalDate = minOf(mesAtual.atDay(20), hoje)

    @Test
    fun `zeramento dentro da janela e rolar para tras nao alteram o saldo dos dias mostrados`() = runTest {
        val usecaseReal = prepararUseCaseReal()
        // Banco falso que REINICIA no marcador de zeramento (dia 11 do mês anterior): só soma depois dele.
        val zeramento = mesAtual.minusMonths(1).atDay(11)
        val origem = mesAtual.minusMonths(8).atDay(1)
        fun bancoFalso(ate: LocalDate): Int {
            val limite = minOf(ate, hoje)
            val inicio = maxOf(origem, zeramento.plusDays(1))
            return generateSequence(inicio) { it.plusDays(1) }
                .takeWhile { !it.isAfter(limite) }
                .sumOf { resumoFalso(it).saldoDiaMinutos }
        }
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } answers {
            bancoFalso(secondArg())
        }

        val viewModel = criarViewModel(usecaseReal)
        val dia = diaDoMes()
        val antes = viewModel.uiState.value.saldosAcumuladosPorDia

        // Parte do banco da véspera do 1º dia do MÊS (já respeitando o zeramento) e soma o mês.
        val esperado = bancoFalso(mesAtual.atDay(1).minusDays(1)) +
            generateSequence(mesAtual.atDay(1)) { it.plusDays(1) }
                .takeWhile { !it.isAfter(dia) }
                .sumOf { resumoFalso(it).saldoDiaMinutos }
        assertEquals(esperado, antes[dia])

        viewModel.carregarMesAnterior()
        avancar()
        viewModel.carregarMesAnterior()
        avancar()
        val depois = viewModel.uiState.value.saldosAcumuladosPorDia

        antes.forEach { (d, saldo) -> assertEquals("saldo do dia $d após rolar", saldo, depois[d]) }
        assertTrue(depois.size > antes.size)
    }

    @Test
    fun `emprego sem banco de horas tem o mesmo saldo por dia com janela de um ou de varios meses`() = runTest {
        val usecaseReal = prepararUseCaseReal()
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } returns 0

        val viewModel = criarViewModel(usecaseReal)
        val dia = diaDoMes()
        val antes = viewModel.uiState.value.saldosAcumuladosPorDia

        // Sem banco o saldo do dia é a soma desde o dia 1 do mês (não desde o início da janela).
        val desdeODia1 = generateSequence(mesAtual.atDay(1)) { it.plusDays(1) }
            .takeWhile { !it.isAfter(dia) }
            .sumOf { resumoFalso(it).saldoDiaMinutos }
        assertEquals(desdeODia1, antes[dia])

        repeat(3) { viewModel.carregarMesAnterior(); avancar() }
        antes.filterKeys { YearMonth.from(it) == mesAtual }
            .forEach { (d, saldo) -> assertEquals("saldo do dia $d", saldo, viewModel.uiState.value.saldosAcumuladosPorDia[d]) }
    }
}
