package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** C-61: nenhum ponto pode ficar a menos de 5 minutos de outro. */
class IntervaloMinimoPontosRegraTest {

    private val dia = LocalDate.of(2026, 10, 12)

    private fun ponto(id: Long, dataHora: LocalDateTime, competencia: LocalDate = dataHora.toLocalDate()) =
        Ponto(
            id = id, empregoId = 1L, dataHora = dataHora, data = competencia,
            horaConsiderada = dataHora.toLocalTime()
        )

    @Test
    fun `mesmo minuto conflita`() {
        val conflito = IntervaloMinimoPontosRegra.conflito(dia.atTime(8, 0, 40), listOf(ponto(1, dia.atTime(8, 0))))

        assertEquals(0L, conflito?.minutos)
    }

    @Test
    fun `quatro minutos antes ou depois conflita`() {
        val vizinhos = listOf(ponto(1, dia.atTime(13, 0)))

        assertEquals(4L, IntervaloMinimoPontosRegra.conflito(dia.atTime(13, 4), vizinhos)?.minutos)
        assertEquals(4L, IntervaloMinimoPontosRegra.conflito(dia.atTime(12, 56), vizinhos)?.minutos)
    }

    @Test
    fun `cinco minutos passa`() {
        val vizinhos = listOf(ponto(1, dia.atTime(13, 0)))

        assertNull(IntervaloMinimoPontosRegra.conflito(dia.atTime(13, 5), vizinhos))
        assertNull(IntervaloMinimoPontosRegra.conflito(dia.atTime(12, 55), vizinhos))
    }

    @Test
    fun `virada da meia noite conflita entre competencias diferentes`() {
        val vespera = ponto(1, dia.minusDays(1).atTime(23, 58))

        assertEquals(4L, IntervaloMinimoPontosRegra.conflito(dia.atTime(0, 2), listOf(vespera))?.minutos)
    }

    @Test
    fun `ignora o proprio ponto na edicao`() {
        val vizinhos = listOf(ponto(7, dia.atTime(8, 0)))

        assertNull(IntervaloMinimoPontosRegra.conflito(dia.atTime(8, 2), vizinhos, ignorarPontoId = 7))
    }

    @Test
    fun `descreve o conflito pela posicao no dia e escolhe o mais proximo`() {
        val vizinhos = listOf(ponto(1, dia.atTime(8, 0)), ponto(2, dia.atTime(8, 6)))

        val conflito = IntervaloMinimoPontosRegra.conflito(dia.atTime(8, 4), vizinhos)

        assertEquals(2L, conflito?.ponto?.id)
        assertEquals(TipoPonto.SAIDA, conflito?.tipo)
    }

    @Test
    fun `busca vizinhos da vespera ao dia seguinte no mesmo emprego`() = runTest {
        val repository = mockk<PontoRepository>()
        coEvery { repository.buscarPorEmpregoEPeriodo(any(), any(), any()) } returns emptyList()

        assertNull(IntervaloMinimoPontosRegra.buscarConflito(repository, 3L, dia.atTime(8, 0)))

        coVerify { repository.buscarPorEmpregoEPeriodo(3L, dia.minusDays(1), dia.plusDays(1)) }
    }
}
