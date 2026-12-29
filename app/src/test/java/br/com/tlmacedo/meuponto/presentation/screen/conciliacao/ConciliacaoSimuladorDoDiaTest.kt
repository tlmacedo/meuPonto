package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.cargo.ObterSalarioVigenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.SimularPagamentoHorasExtrasUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalDate

/** Simulador do dia e coletor: falhas não são engolidas, gate de release e emprego ausente com minutos PAGO. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConciliacaoSimuladorDoDiaTest {

    private val data = LocalDate.of(2026, 10, 15)
    private val salario = mockk<ObterSalarioVigenteUseCase>()
    private val versoes = mockk<VersaoJornadaRepository>()
    private val simulador = SimuladorDoDia(contextoDeTeste(), resolvedorDeTeste(contextoDeTeste()), SimularPagamentoHorasExtrasUseCase(salario, versoes), versoes)

    private fun preparar() {
        coEvery { salario.invoke(any(), any()) } returns 6000.0
        coEvery { versoes.buscarPorEmpregoEData(any(), any()) } returns VersaoJornada(empregoId = 1, dataInicio = LocalDate.of(2026, 1, 1))
    }

    private fun estadoComPago() = ConciliacaoUiState(
        diaSelecionado = data,
        decisoesForm = listOf(DecisaoForm(categoria = CategoriaHora.DIURNA, tipo = TipoMovimentoConciliacao.PAGO, minutos = "01:00", justificativa = "Folha"))
    )

    @Test
    fun `falha ao ler a versao vira falha da simulacao e nao subestima o noturno em silencio`() = runTest {
        preparar()
        val causa = RuntimeException("banco indisponivel")
        coEvery { versoes.buscarPorEmpregoEData(any(), any()) } throws causa
        val r = simulador.simular(1L, data, MinutosPagos(60, 60), 6000.0)
        assertTrue(r.isFailure)
        val e = r.exceptionOrNull()!!
        assertTrue(e is IllegalStateException)
        assertSame(causa, e.cause)
        assertTrue(e.message!!.startsWith("Não foi possível ler a jornada"))
    }

    @Test
    fun `cancelamento na leitura da versao e relancado`() = runTest {
        preparar()
        coEvery { versoes.buscarPorEmpregoEData(any(), any()) } throws CancellationException("cancelado")
        try {
            simulador.simular(1L, data, MinutosPagos(60, 60), 6000.0)
            fail("deveria relançar a CancellationException")
        } catch (e: CancellationException) {
            assertEquals("cancelado", e.message)
        }
    }

    @Test
    fun `coletor com simulacao desligada nem calcula`() = runTest {
        preparar()
        val estado = MutableStateFlow(estadoComPago())
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            estado.coletarSimulacao(simulador, { 1L }, { 0L }, { _, f -> estado.value = f(estado.value); true }, habilitada = false)
        }
        job.join() // com o gate desligado o coletor termina na hora
        assertNull(estado.value.simulacao)
        assertNull(estado.value.erroSimulacao)
        coVerify(exactly = 0) { versoes.buscarPorEmpregoEData(any(), any()) }
        coVerify(exactly = 0) { salario.invoke(any(), any()) }
    }

    @Test
    fun `coletor com simulacao ligada calcula`() = runTest {
        preparar()
        val estado = MutableStateFlow(estadoComPago())
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            estado.coletarSimulacao(simulador, { 1L }, { 0L }, { _, f -> estado.value = f(estado.value); true }, habilitada = true)
        }
        assertNotNull(estado.value.simulacao)
        job.cancel()
    }

    @Test
    fun `sem emprego com minutos PAGO informa o motivo em vez de bloco vazio`() = runTest {
        preparar()
        val estado = MutableStateFlow(estadoComPago())
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            estado.coletarSimulacao(simulador, { null }, { 0L }, { _, f -> estado.value = f(estado.value); true }, habilitada = true)
        }
        assertNull(estado.value.simulacao)
        assertEquals("Emprego não identificado para simular", estado.value.erroSimulacao)
        job.cancel()
    }

    @Test
    fun `falha na leitura da versao aparece como erro da simulacao no coletor`() = runTest {
        preparar()
        coEvery { versoes.buscarPorEmpregoEData(any(), any()) } throws RuntimeException("banco indisponivel")
        val estado = MutableStateFlow(estadoComPago())
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            estado.coletarSimulacao(simulador, { 1L }, { 0L }, { _, f -> estado.value = f(estado.value); true }, habilitada = true)
        }
        assertNull(estado.value.simulacao)
        assertTrue(estado.value.erroSimulacao!!.startsWith("Não foi possível ler a jornada"))
        job.cancel()
    }
}
