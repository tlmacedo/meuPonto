package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

/**
 * Resumo do cabeçalho por ciclo do banco (Task 3 do seletor Mês de RH | Ciclo). Hoje = 25/10/2026,
 * mês de RH com início no dia 11 (11/10 a 10/11) e banco trimestral (ciclos 01/07-30/09, 01/10-31/12).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryCicloResumoTest {

    private val h = HistoryVmHarness()

    private val cicloAtual = LocalDate.of(2026, 10, 1) to LocalDate.of(2026, 12, 31)
    private val cicloAnterior = LocalDate.of(2026, 7, 1) to LocalDate.of(2026, 9, 30)
    private val mesRhAtual = LocalDate.of(2026, 10, 11) to LocalDate.of(2026, 11, 10)

    private val versaoComBanco = VersaoJornada(
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        diaInicioFechamentoRH = 11,
        bancoHorasHabilitado = true,
        periodoBancoMeses = 3,
        dataInicioCicloBancoAtual = LocalDate.of(2026, 10, 1)
    )

    private val preferenciaCiclo = MutableStateFlow(true)

    @Before
    fun setUp() {
        h.preparar()
        every { h.preferenciasRepository.observarHistoricoResumoCiclo() } returns preferenciaCiclo
        coEvery { h.versaoJornadaRepository.buscarVigente(1L) } returns versaoComBanco
    }

    @After
    fun tearDown() = h.encerrar()

    private fun HistoryUiState.intervalo() = periodoResumoVisivel.dataInicio to periodoResumoVisivel.dataFim

    private fun verificarCargaDoResumo(intervalo: Pair<LocalDate, LocalDate>, vezes: Int) =
        verify(exactly = vezes) {
            h.pontoRepository.observarPorEmpregoEPeriodo(1L, intervalo.first, intervalo.second)
        }

    @Test
    fun `modo Mes de RH segue identico ao comportamento atual`() {
        preferenciaCiclo.value = false

        val estado = h.criarViewModel().uiState.value

        assertEquals(ModoResumo.MES_RH, estado.modoResumoEfetivo)
        assertEquals(estado.mesRhVisivel, estado.periodoResumoVisivel)
        assertEquals(mesRhAtual, estado.intervalo())
        assertTrue(estado.resumoEmDia)
        verificarCargaDoResumo(mesRhAtual, 1)
    }

    @Test
    fun `modo Ciclo com banco carrega o resumo do ciclo que contem o dia visivel`() {
        val estado = h.criarViewModel().uiState.value

        assertEquals(ModoResumo.CICLO, estado.modoResumoEfetivo)
        assertEquals(cicloAtual, estado.intervalo())
        assertEquals(estado.periodoResumoVisivel, estado.periodoDoResumo)
        assertTrue(estado.resumoEmDia)
        verificarCargaDoResumo(cicloAtual, 1)
        verificarCargaDoResumo(mesRhAtual, 0)
    }

    @Test
    fun `saldo do ciclo fechado com saldo inicial zero e o banco acumulado no ultimo dia do ciclo`() {
        // Banco acumulado dia a dia (10 min por dia); o resumo soma os mesmos 10 min/dia do intervalo pedido.
        val serie = generateSequence(cicloAnterior.first) { it.plusDays(1) }
            .takeWhile { it <= cicloAnterior.second }
            .withIndex().associate { (i, dia) -> dia to (i + 1) * 10 }
        coEvery {
            h.calcularBancoHorasUseCase.calcularSerieBancoHistoricoNoIntervalo(1L, cicloAnterior.first, cicloAnterior.second)
        } returns serie
        coEvery {
            h.montarDias(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } answers {
            val dias = arg<LocalDate>(4).toEpochDay() - arg<LocalDate>(3).toEpochDay() + 1
            ResultadoDiasHistorico(
                emptyList(), emptyMap(), ResumoPeriodo(saldoPeriodoMinutos = (dias * 10).toInt()), emptyList(), emptyList()
            )
        }
        val viewModel = h.criarViewModel()

        viewModel.definirDiaVisivel(LocalDate.of(2026, 8, 15))
        h.avancar()

        val estado = viewModel.uiState.value
        assertEquals(cicloAnterior, estado.intervalo())
        assertEquals(0, estado.saldoInicialPeriodo)
        val bancoNoUltimoDia = h.calcularBancoHorasUseCase
            .let { kotlinx.coroutines.runBlocking { it.calcularSerieBancoHistoricoNoIntervalo(1L, cicloAnterior.first, cicloAnterior.second) } }
            .values.lastOrNull()
        assertEquals(bancoNoUltimoDia, estado.saldoTotalMinutos)
    }

    @Test
    fun `rolar para outro ciclo recarrega e rolar dentro do mesmo ciclo nao recarrega`() {
        val viewModel = h.criarViewModel()

        // Outro mês de RH, mesmo ciclo: nenhuma nova carga.
        viewModel.definirDiaVisivel(LocalDate.of(2026, 11, 20))
        viewModel.definirDiaVisivel(LocalDate.of(2026, 12, 5))
        h.avancar()
        verificarCargaDoResumo(cicloAtual, 1)

        viewModel.definirDiaVisivel(LocalDate.of(2026, 8, 15))
        h.avancar()

        verificarCargaDoResumo(cicloAnterior, 1)
        verificarCargaDoResumo(cicloAtual, 1)
        assertEquals(cicloAnterior, viewModel.uiState.value.intervalo())
        assertTrue(viewModel.uiState.value.resumoEmDia)
    }

    @Test
    fun `alternar a preferencia recarrega o resumo no novo modo`() {
        val viewModel = h.criarViewModel()

        preferenciaCiclo.value = false
        h.avancar()

        assertEquals(ModoResumo.MES_RH, viewModel.uiState.value.modoResumoEfetivo)
        assertEquals(mesRhAtual, viewModel.uiState.value.intervalo())
        assertTrue(viewModel.uiState.value.resumoEmDia)
        verificarCargaDoResumo(mesRhAtual, 1)
    }

    @Test
    fun `sem banco o resumo fica no mes de RH e a preferencia nao e alterada`() {
        coEvery { h.versaoJornadaRepository.buscarVigente(1L) } returns versaoComBanco.copy(bancoHorasHabilitado = false)

        val viewModel = h.criarViewModel()

        val estado = viewModel.uiState.value
        assertTrue(estado.resumoPorCiclo)
        assertFalse(estado.bancoHorasHabilitado)
        assertEquals(ModoResumo.MES_RH, estado.modoResumoEfetivo)
        assertEquals(estado.mesRhVisivel, estado.periodoResumoVisivel)
        assertTrue(estado.resumoEmDia)
        coVerify(exactly = 0) { h.preferenciasRepository.definirHistoricoResumoCiclo(any()) }
    }

    @Test
    fun `saldo inicial indisponivel no modo Ciclo marca a flag`() {
        coEvery { h.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } throws
            IllegalStateException("banco indisponível")

        val estado = h.criarViewModel().uiState.value

        assertEquals(ModoResumo.CICLO, estado.modoResumoEfetivo)
        assertTrue(estado.resumoSemSaldoInicial)
        assertTrue(estado.saldoInicialIndisponivel)
    }

    @Test
    fun `troca de emprego sem banco usa Mes de RH e voltar restaura Ciclo`() {
        coEvery { h.versaoJornadaRepository.buscarVigente(2L) } returns null
        val viewModel = h.criarViewModel()
        assertEquals(ModoResumo.CICLO, viewModel.uiState.value.modoResumoEfetivo)

        h.empregoAtivo.value = h.emprego(id = 2L, nome = "B")
        h.avancar()
        val semBanco = viewModel.uiState.value
        assertEquals(ModoResumo.MES_RH, semBanco.modoResumoEfetivo)
        assertTrue(semBanco.resumoPorCiclo)
        assertEquals(semBanco.mesRhVisivel, semBanco.periodoDoResumo)

        h.empregoAtivo.value = h.emprego(id = 1L, nome = "A")
        h.avancar()
        val comBanco = viewModel.uiState.value
        assertEquals(ModoResumo.CICLO, comBanco.modoResumoEfetivo)
        assertEquals(cicloAtual, comBanco.intervalo())
        assertTrue(comBanco.resumoEmDia)
    }

    @Test
    fun `falha ao carregar o resumo do ciclo marca erroResumo e solta o periodo`() {
        every { h.feriadoRepository.observarTodosAtivos() } returns flow { throw IOException("falha no resumo") }

        val estado = h.criarViewModel().uiState.value

        assertEquals(ModoResumo.CICLO, estado.modoResumoEfetivo)
        assertTrue(estado.erroResumo)
        assertNull(estado.periodoDoResumo)
        assertFalse(estado.resumoEmDia)
    }

    @Test
    fun `exportar no modo Ciclo usa o intervalo do ciclo e o nome do arquivo o reflete`() {
        val viewModel = h.criarViewModel()
        val eventos = mutableListOf<HistoryUiEvent>()
        val coleta = CoroutineScope(h.dispatcher).launch { viewModel.uiEvent.collect { evento -> eventos += evento } }
        every { h.exportarRelatorioCsvUseCase(any<GerarResumoPeriodoUseCase.ResumoPeriodo>()) } returns "a;b"

        viewModel.exportarParaCsv()
        h.avancar()

        coVerify(exactly = 1) { h.gerarResumoPeriodoUseCase(1L, cicloAtual.first, cicloAtual.second, any()) }
        val compartilhado = eventos.filterIsInstance<HistoryUiEvent.CompartilharCsv>().single()
        assertEquals(nomeArquivoCsv(viewModel.uiState.value.periodoResumoVisivel), compartilhado.nomeArquivo)
        assertEquals("meuponto_relatorio_01_10_26-31_12_26.csv", compartilhado.nomeArquivo)
        coleta.cancel()
    }

    @Test
    fun `ciclo atual com fim futuro e inicio passado nao vira previsao`() {
        val ciclo = h.criarViewModel().uiState.value.periodoResumoVisivel

        // O período lê LocalDate.now() direto, sem o relógio injetado no ViewModel: os dois precisam do mesmo "hoje".
        val hoje = h.hoje
        mockkStatic(LocalDate::class)
        try {
            every { LocalDate.now() } returns hoje

            assertTrue(ciclo.contemHoje)
            assertFalse(ciclo.isFuturo)
        } finally {
            unmockkStatic(LocalDate::class)
        }
        assertEquals(DIA_FECHAMENTO_CICLO, ciclo.diaInicioFechamento)
    }

    @Test
    fun `rotulo do ciclo sempre sai como intervalo`() {
        val ciclo = PeriodoHistorico(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), DIA_FECHAMENTO_CICLO)

        assertTrue(" a " in ciclo.descricaoFormatada(recursosHistorico))
        assertTrue(" a " in ciclo.rotuloIntervalo(recursosHistorico))
    }
}
