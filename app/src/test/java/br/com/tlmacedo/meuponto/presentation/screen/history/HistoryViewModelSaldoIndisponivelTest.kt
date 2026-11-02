package br.com.tlmacedo.meuponto.presentation.screen.history

import io.mockk.coEvery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/** Saldo inicial indisponível não vira zero no estado do Histórico (limpeza PR A, Task 1). */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelSaldoIndisponivelTest {

    private val h = HistoryVmHarness()
    private val dia = LocalDate.of(2026, 3, 3)

    @Before
    fun setUp() = h.preparar()

    @After
    fun tearDown() = h.encerrar()

    @Test
    fun `calculo do saldo inicial falhando marca indisponivel e saldo acumulado nulo`() {
        coEvery { h.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } throws
            IllegalStateException("banco indisponível")

        val estado = h.criarViewModel().uiState.value

        assertTrue(estado.saldoInicialIndisponivel)
        assertNull(estado.saldoAcumuladoAte(dia))
    }

    @Test
    fun `calculo normal mantem a flag falsa e os numeros de sempre`() {
        val estado = h.criarViewModel().uiState.value

        assertFalse(estado.saldoInicialIndisponivel)
        assertEquals(0, estado.saldoAcumuladoAte(dia))
    }

    @Test
    fun `paraNovoEmprego zera a flag`() {
        val estado = HistoryUiState(
            janelaSemSaldoInicial = true, resumoSemSaldoInicial = true
        ).paraNovoEmprego(dia)

        assertFalse(estado.saldoInicialIndisponivel)
        assertEquals(75, estado.copy(saldoInicialPeriodo = 75).saldoAcumuladoAte(dia))
    }

    @Test
    fun `indisponivel e derivado das duas flags-fonte`() {
        assertTrue(HistoryUiState(janelaSemSaldoInicial = true).saldoInicialIndisponivel)
        assertTrue(HistoryUiState(resumoSemSaldoInicial = true).saldoInicialIndisponivel)
        assertFalse(HistoryUiState().saldoInicialIndisponivel)
    }
}
