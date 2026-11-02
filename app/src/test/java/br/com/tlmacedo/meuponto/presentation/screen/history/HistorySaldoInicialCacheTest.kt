package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Regras de segurança do cache do saldo inicial (Onda 1B, Task 11a, fix round 1). */
class HistorySaldoInicialCacheTest {

    private val banco = mockk<CalcularBancoHorasUseCase>()
    private var chamadas = 0
    private var hoje: LocalDate = LocalDate.of(2026, 10, 25)
    private val cache = HistorySaldoInicialCache(HistorySaldoCalculador(banco) { hoje }) { hoje }

    private val passado = LocalDate.of(2026, 8, 1)
    private val futuro = LocalDate.of(2026, 10, 25).plusMonths(2).withDayOfMonth(1)

    @Test
    fun `falha de calculo devolve null (indisponivel) e nao e gravada no cache`() = runTest {
        var falhar = true
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } answers {
            chamadas++
            if (falhar) error("banco indisponível") else 90
        }

        assertNull(cache.obter(1L, passado))
        falhar = false
        assertEquals(90, cache.obter(1L, passado))
        assertEquals(90, cache.obter(1L, passado))

        assertEquals(2, chamadas)
    }

    @Test
    fun `mes passado e reaproveitado e invalidar recalcula`() = runTest {
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } answers { chamadas++; 10 }

        cache.obter(1L, passado)
        cache.obter(1L, passado)
        assertEquals(1, chamadas)

        cache.invalidar()
        cache.obter(1L, passado)
        assertEquals(2, chamadas)
    }

    @Test
    fun `mes futuro nao e reaproveitado depois da virada do dia`() = runTest {
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } answers { chamadas++; 10 }
        hoje = LocalDate.of(2026, 10, 25)

        cache.obter(1L, futuro)
        cache.obter(1L, futuro)
        assertEquals(1, chamadas)

        hoje = hoje.plusDays(1)
        cache.obter(1L, futuro)
        assertEquals(2, chamadas)
    }

    @Test
    fun `mes passado sobrevive a virada do dia`() = runTest {
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } answers { chamadas++; 10 }

        cache.obter(1L, passado)
        hoje = hoje.plusDays(1)
        cache.obter(1L, passado)

        assertEquals(1, chamadas)
    }

    @Test
    fun `empregos diferentes tem entradas separadas`() = runTest {
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } answers { chamadas++; 10 }

        cache.obter(1L, passado)
        cache.obter(2L, passado)

        assertEquals(2, chamadas)
    }

    @Test
    fun `calculo em voo iniciado antes de invalidar nao grava o valor velho`() = runTest(UnconfinedTestDispatcher()) {
        val liberar = CompletableDeferred<Unit>()
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } coAnswers {
            val n = ++chamadas
            if (n == 1) { liberar.await(); 10 } else 20
        }

        val velho = async { cache.obter(1L, passado) }
        cache.invalidar()
        liberar.complete(Unit)
        assertEquals(10, velho.await())

        assertEquals(20, cache.obter(1L, passado))
        assertEquals(2, chamadas)
    }

    @Test
    fun `cancelamento durante o calculo propaga e nao grava`() = runTest(UnconfinedTestDispatcher()) {
        val liberar = CompletableDeferred<Unit>()
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } coAnswers {
            chamadas++
            try { liberar.await() } catch (e: CancellationException) { throw IllegalStateException("engolido") }
            10
        }
        var resultado: Result<Int?>? = null
        val job = launch { resultado = runCatching { cache.obter(1L, passado) } }
        job.cancelAndJoin()

        assertTrue(job.isCancelled)
        assertTrue(resultado!!.exceptionOrNull() is CancellationException)
        coEvery { banco.calcularBancoHistoricoAteData(any(), any()) } coAnswers { chamadas++; 10 }
        assertEquals(10, cache.obter(1L, passado))
        assertEquals(2, chamadas)
    }
}
