package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Marca do dia dentro do período do resumo (mês de RH ou ciclo do banco). */
class HistoryMarcaPeriodoTest {

    private val mesRh = PeriodoHistorico(LocalDate.of(2026, 10, 11), LocalDate.of(2026, 11, 10), 11)

    @Test
    fun `dia antes do periodo nao tem marca`() =
        assertEquals(MarcaPeriodo.NENHUMA, marcaDoDiaNoPeriodo(LocalDate.of(2026, 10, 10), mesRh))

    @Test
    fun `primeiro dia do periodo`() =
        assertEquals(MarcaPeriodo.PRIMEIRO, marcaDoDiaNoPeriodo(LocalDate.of(2026, 10, 11), mesRh))

    @Test
    fun `dia no meio do periodo`() =
        assertEquals(MarcaPeriodo.DENTRO, marcaDoDiaNoPeriodo(LocalDate.of(2026, 10, 20), mesRh))

    @Test
    fun `ultimo dia do periodo`() =
        assertEquals(MarcaPeriodo.ULTIMO, marcaDoDiaNoPeriodo(LocalDate.of(2026, 11, 10), mesRh))

    @Test
    fun `dia depois do periodo nao tem marca`() =
        assertEquals(MarcaPeriodo.NENHUMA, marcaDoDiaNoPeriodo(LocalDate.of(2026, 11, 11), mesRh))

    @Test
    fun `sem periodo nao tem marca`() =
        assertEquals(MarcaPeriodo.NENHUMA, marcaDoDiaNoPeriodo(LocalDate.of(2026, 10, 20), null))

    @Test
    fun `periodo de um dia e primeiro e ultimo`() {
        val umDia = PeriodoHistorico(LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 15))
        assertEquals(MarcaPeriodo.PRIMEIRO_E_ULTIMO, marcaDoDiaNoPeriodo(LocalDate.of(2026, 10, 15), umDia))
        assertEquals(MarcaPeriodo.NENHUMA, marcaDoDiaNoPeriodo(LocalDate.of(2026, 10, 16), umDia))
    }

    @Test
    fun `periodo de ciclo marca inicio, meio e fim`() {
        val ciclo = PeriodoHistorico(
            LocalDate.of(2026, 8, 11), LocalDate.of(2027, 2, 10), DIA_FECHAMENTO_CICLO
        )
        assertEquals(MarcaPeriodo.PRIMEIRO, marcaDoDiaNoPeriodo(LocalDate.of(2026, 8, 11), ciclo))
        assertEquals(MarcaPeriodo.DENTRO, marcaDoDiaNoPeriodo(LocalDate.of(2026, 12, 31), ciclo))
        assertEquals(MarcaPeriodo.ULTIMO, marcaDoDiaNoPeriodo(LocalDate.of(2027, 2, 10), ciclo))
    }

    @Test
    fun `contem inclui as duas bordas e exclui fora`() {
        assertTrue(mesRh.contem(LocalDate.of(2026, 10, 11)))
        assertTrue(mesRh.contem(LocalDate.of(2026, 11, 10)))
        assertFalse(mesRh.contem(LocalDate.of(2026, 10, 10)))
        assertFalse(mesRh.contem(LocalDate.of(2026, 11, 11)))
    }
}
