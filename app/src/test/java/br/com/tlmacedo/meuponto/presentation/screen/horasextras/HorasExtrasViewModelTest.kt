package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import app.cash.turbine.test
import android.content.Context
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.DiaComHoraExtra
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ListarDiasComHoraExtraUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HorasExtrasViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase
    private lateinit var listarDiasComHoraExtraUseCase: ListarDiasComHoraExtraUseCase
    private lateinit var versaoJornadaRepository: VersaoJornadaRepository

    private val fuso = ZoneId.of("America/Boa_Vista")

    private val empregoAtivo = mockk<Emprego>(relaxed = true) {
        every { id } returns 1L
    }

    @Before
    fun setup() {
        obterEmpregoAtivoUseCase = mockk()
        listarDiasComHoraExtraUseCase = mockk()
        versaoJornadaRepository = mockk()
        coEvery { obterEmpregoAtivoUseCase() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(empregoAtivo)
        coEvery { listarDiasComHoraExtraUseCase(any(), any(), any()) } returns emptyList()
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(any(), any()) } returns null
    }

    private fun criarViewModel(hoje: LocalDate = LocalDate.of(2026, 11, 10)) =
        HorasExtrasViewModel(
            mockk<Context> { every { resources } returns recursosDeArquivo() },
            obterEmpregoAtivoUseCase,
            listarDiasComHoraExtraUseCase,
            versaoJornadaRepository,
            Clock.fixed(hoje.atStartOfDay(fuso).toInstant(), fuso)
        )

    private fun versao(
        fechamentoRh: Int = 1,
        banco: Boolean = false,
        inicioCiclo: LocalDate? = null,
        mesesBanco: Int = 3
    ) = VersaoJornada(
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        diaInicioFechamentoRH = fechamentoRh,
        bancoHorasHabilitado = banco,
        periodoBancoMeses = if (banco) mesesBanco else 0,
        dataInicioCicloBancoAtual = inicioCiclo
    )

    @Test
    fun `deve buscar dias com hora extra quando as duas datas forem selecionadas`() = runTest {
        val dataInicio = LocalDate.of(2026, 9, 1)
        val dataFim = LocalDate.of(2026, 9, 5)
        val diasEsperados = listOf(
            DiaComHoraExtra(data = dataInicio, saldoMinutos = 90, justificativa = "Fechamento mensal")
        )
        coEvery { listarDiasComHoraExtraUseCase(1L, dataInicio, dataFim) } returns diasEsperados
        val viewModel = criarViewModel()

        viewModel.onAction(HorasExtrasAction.AlterarDataInicio(dataInicio))
        viewModel.onAction(HorasExtrasAction.AlterarDataFim(dataFim))

        assertEquals(diasEsperados, viewModel.uiState.value.dias)
        assertTrue(!viewModel.uiState.value.isLoading)
    }

    @Test
    fun `data final anterior a data inicial deve emitir mensagem de erro e nao buscar`() = runTest {
        val viewModel = criarViewModel()
        viewModel.onAction(HorasExtrasAction.AlterarDataInicio(LocalDate.of(2026, 12, 10)))

        viewModel.eventos.test {
            viewModel.onAction(HorasExtrasAction.AlterarDataFim(LocalDate.of(2026, 12, 1)))
            assertTrue(awaitItem() is HorasExtrasEvent.MostrarMensagem)
        }
        coVerify(exactly = 0) {
            listarDiasComHoraExtraUseCase(any(), LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1))
        }
    }

    @Test
    fun `sem emprego cadastrado abre sem datas e sem loading`() = runTest {
        coEvery { obterEmpregoAtivoUseCase() } returns ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado

        val viewModel = criarViewModel()

        assertNull(viewModel.uiState.value.dataInicio)
        assertNull(viewModel.uiState.value.dataFim)
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.dias.isEmpty())
    }

    @Test
    fun `abre no mes vigente do RH e gera o relatorio`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns versao(fechamentoRh = 21)

        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))

        val estado = viewModel.uiState.value
        assertEquals(LocalDate.of(2026, 10, 21), estado.dataInicio)
        assertEquals(LocalDate.of(2026, 11, 20), estado.dataFim)
        assertEquals(PeriodoHorasExtras.MES_RH, estado.periodoSelecionado)
        coVerify { listarDiasComHoraExtraUseCase(1L, LocalDate.of(2026, 10, 21), LocalDate.of(2026, 11, 20)) }
    }

    @Test
    fun `virada de ano com fechamento no dia 21`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns versao(fechamentoRh = 21)

        val viewModel = criarViewModel(LocalDate.of(2027, 1, 5))

        assertEquals(LocalDate.of(2026, 12, 21), viewModel.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2027, 1, 20), viewModel.uiState.value.dataFim)
    }

    @Test
    fun `selecionar CICLO_BANCO preenche as datas do ciclo`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns
            versao(banco = true, inicioCiclo = LocalDate.of(2026, 9, 1), mesesBanco = 3)
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))
        assertTrue(viewModel.uiState.value.cicloBancoDisponivel)

        viewModel.onAction(HorasExtrasAction.SelecionarPeriodo(PeriodoHorasExtras.CICLO_BANCO))

        val estado = viewModel.uiState.value
        assertEquals(LocalDate.of(2026, 9, 1), estado.dataInicio)
        assertEquals(LocalDate.of(2026, 11, 30), estado.dataFim)
        assertEquals(PeriodoHorasExtras.CICLO_BANCO, estado.periodoSelecionado)
    }

    @Test
    fun `sem versao de jornada abre no mes civil sem ciclo do banco`() = runTest {
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))

        val estado = viewModel.uiState.value
        assertEquals(LocalDate.of(2026, 11, 1), estado.dataInicio)
        assertEquals(LocalDate.of(2026, 11, 30), estado.dataFim)
        assertFalse(estado.cicloBancoDisponivel)
    }

    @Test
    fun `banco sem data de inicio do ciclo oculta o atalho`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns
            versao(banco = true, inicioCiclo = null)

        val viewModel = criarViewModel()

        assertFalse(viewModel.uiState.value.cicloBancoDisponivel)
    }

    @Test
    fun `editar data manual vira PERSONALIZADO e voltar ao atalho recalcula`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns versao(fechamentoRh = 1)
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))

        viewModel.onAction(HorasExtrasAction.AlterarDataFim(LocalDate.of(2026, 11, 15)))
        assertEquals(PeriodoHorasExtras.PERSONALIZADO, viewModel.uiState.value.periodoSelecionado)

        viewModel.onAction(HorasExtrasAction.SelecionarPeriodo(PeriodoHorasExtras.MES_RH))
        assertEquals(PeriodoHorasExtras.MES_RH, viewModel.uiState.value.periodoSelecionado)
        assertEquals(LocalDate.of(2026, 11, 1), viewModel.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2026, 11, 30), viewModel.uiState.value.dataFim)
    }

    @Test
    fun `falha ao buscar versao da jornada nao derruba e cai no mes civil`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(any(), any()) } throws
            IllegalStateException("falha simulada no banco")

        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))

        val estado = viewModel.uiState.value
        assertEquals(LocalDate.of(2026, 11, 1), estado.dataInicio)
        assertEquals(LocalDate.of(2026, 11, 30), estado.dataFim)
        assertFalse(estado.cicloBancoDisponivel)
        assertEquals(PeriodoHorasExtras.MES_RH, estado.periodoSelecionado)
    }

    @Test
    fun `expoe logo e nome do emprego ativo para a barra superior`() = runTest {
        val emprego = mockk<Emprego>(relaxed = true) {
            every { id } returns 1L
            every { logo } returns "emprego_1/logo.png"
            every { nome } returns "Sidia Instituto"
            every { apelido } returns "SIDIA"
        }
        coEvery { obterEmpregoAtivoUseCase() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)

        val viewModel = criarViewModel()

        assertEquals("emprego_1/logo.png", viewModel.uiState.value.empregoLogo)
        assertEquals("SIDIA", viewModel.uiState.value.empregoNome)
    }

    @Test
    fun `sem apelido usa o nome do emprego`() = runTest {
        val emprego = mockk<Emprego>(relaxed = true) {
            every { id } returns 1L
            every { logo } returns null
            every { nome } returns "Sidia Instituto"
            every { apelido } returns null
        }
        coEvery { obterEmpregoAtivoUseCase() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)

        val viewModel = criarViewModel()

        assertEquals("Sidia Instituto", viewModel.uiState.value.empregoNome)
        assertNull(viewModel.uiState.value.empregoLogo)
    }

    // ── Navegação anterior/próximo ─────────────────────────────────────────

    @Test
    fun `mes RH anterior volta um mes do RH e proximo fica desabilitado no periodo atual`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns versao(fechamentoRh = 21)
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))
        // Período atual: 21/10 a 20/11, que contém hoje.
        assertFalse(viewModel.uiState.value.podeAvancar)

        viewModel.onAction(HorasExtrasAction.PeriodoAnterior)

        val estado = viewModel.uiState.value
        assertEquals(LocalDate.of(2026, 9, 21), estado.dataInicio)
        assertEquals(LocalDate.of(2026, 10, 20), estado.dataFim)
        assertEquals(PeriodoHorasExtras.MES_RH, estado.periodoSelecionado)
        assertTrue(estado.podeAvancar)
        coVerify { listarDiasComHoraExtraUseCase(1L, LocalDate.of(2026, 9, 21), LocalDate.of(2026, 10, 20)) }
    }

    @Test
    fun `proximo volta ao mes atual do RH depois de um anterior`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns versao(fechamentoRh = 21)
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))
        viewModel.onAction(HorasExtrasAction.PeriodoAnterior)

        viewModel.onAction(HorasExtrasAction.PeriodoProximo)

        assertEquals(LocalDate.of(2026, 10, 21), viewModel.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2026, 11, 20), viewModel.uiState.value.dataFim)
    }

    @Test
    fun `proximo no periodo atual nao avanca para o futuro`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns versao(fechamentoRh = 21)
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))

        viewModel.onAction(HorasExtrasAction.PeriodoProximo)

        assertEquals(LocalDate.of(2026, 10, 21), viewModel.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2026, 11, 20), viewModel.uiState.value.dataFim)
    }

    @Test
    fun `anterior na virada de ano passa por dezembro`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns versao(fechamentoRh = 21)
        val viewModel = criarViewModel(LocalDate.of(2027, 1, 5)) // 21/12/2026 a 20/01/2027

        viewModel.onAction(HorasExtrasAction.PeriodoAnterior)

        assertEquals(LocalDate.of(2026, 11, 21), viewModel.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2026, 12, 20), viewModel.uiState.value.dataFim)
    }

    @Test
    fun `ciclo do banco anterior volta um ciclo`() = runTest {
        coEvery { versaoJornadaRepository.buscarPorEmpregoEData(1L, any()) } returns
            versao(banco = true, inicioCiclo = LocalDate.of(2026, 9, 1), mesesBanco = 3)
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))
        viewModel.onAction(HorasExtrasAction.SelecionarPeriodo(PeriodoHorasExtras.CICLO_BANCO))

        viewModel.onAction(HorasExtrasAction.PeriodoAnterior)

        val estado = viewModel.uiState.value
        assertEquals(LocalDate.of(2026, 6, 1), estado.dataInicio)
        assertEquals(LocalDate.of(2026, 8, 31), estado.dataFim)
        assertEquals(PeriodoHorasExtras.CICLO_BANCO, estado.periodoSelecionado)
    }

    @Test
    fun `periodo personalizado desloca o intervalo pelo mesmo numero de dias`() = runTest {
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))
        viewModel.onAction(HorasExtrasAction.AlterarDataInicio(LocalDate.of(2026, 10, 1)))
        viewModel.onAction(HorasExtrasAction.AlterarDataFim(LocalDate.of(2026, 10, 10))) // 10 dias

        viewModel.onAction(HorasExtrasAction.PeriodoAnterior)

        assertEquals(LocalDate.of(2026, 9, 21), viewModel.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2026, 9, 30), viewModel.uiState.value.dataFim)
        assertEquals(PeriodoHorasExtras.PERSONALIZADO, viewModel.uiState.value.periodoSelecionado)

        viewModel.onAction(HorasExtrasAction.PeriodoProximo)
        assertEquals(LocalDate.of(2026, 10, 1), viewModel.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2026, 10, 10), viewModel.uiState.value.dataFim)
    }

    @Test
    fun `sem versao o anterior anda pelo mes civil`() = runTest {
        val viewModel = criarViewModel(LocalDate.of(2026, 11, 10))

        viewModel.onAction(HorasExtrasAction.PeriodoAnterior)

        assertEquals(LocalDate.of(2026, 10, 1), viewModel.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2026, 10, 31), viewModel.uiState.value.dataFim)
    }

    @Test
    fun `navegar sem datas definidas nao faz nada`() = runTest {
        coEvery { obterEmpregoAtivoUseCase() } returns ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado
        val viewModel = criarViewModel()

        viewModel.onAction(HorasExtrasAction.PeriodoAnterior)

        assertNull(viewModel.uiState.value.dataInicio)
        assertFalse(viewModel.uiState.value.podeAvancar)
    }
}
