package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

/** O cálculo do saldo inicial só devolve null em falha real; o cancelamento nunca é engolido. */
class HistorySaldoCalculadorTest {

    private val banco = mockk<CalcularBancoHorasUseCase>()
    private val calculador = HistorySaldoCalculador(banco)
    private val passado = LocalDate.of(2026, 8, 1)

    @Test
    fun `cancelamento e relancado em vez de virar null`() = runTest {
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } throws CancellationException("cancelado")

        assertThrows(CancellationException::class.java) {
            kotlinx.coroutines.runBlocking { calculador.calcularSaldoInicialOuNull(1L, passado) }
        }
    }

    @Test
    fun `falha real devolve null`() = runTest {
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } throws IllegalStateException("banco indisponível")

        assertNull(calculador.calcularSaldoInicialOuNull(1L, passado))
    }

    @Test
    fun `sucesso devolve o saldo`() = runTest {
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } returns 75

        assertEquals(75, calculador.calcularSaldoInicialOuNull(1L, passado))
    }
}
