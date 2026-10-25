package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** Casos de [mesRhDoDia]: mês de RH que contém um dia, dado o dia de início do fechamento. */
class MesRhTest {

    private fun mes(data: String, diaInicio: Int): Pair<LocalDate, LocalDate> =
        mesRhDoDia(LocalDate.parse(data), diaInicio).let { it.dataInicio to it.dataFim }

    @Test
    fun `dia depois do inicio pertence ao mes de RH que comeca no mesmo mes`() {
        assertEquals(
            LocalDate.parse("2026-10-11") to LocalDate.parse("2026-11-10"),
            mes("2026-10-20", 11)
        )
    }

    @Test
    fun `dia antes do inicio pertence ao mes de RH que comecou no mes anterior`() {
        assertEquals(
            LocalDate.parse("2026-09-11") to LocalDate.parse("2026-10-10"),
            mes("2026-10-05", 11)
        )
    }

    @Test
    fun `virada de ano`() {
        assertEquals(
            LocalDate.parse("2025-12-11") to LocalDate.parse("2026-01-10"),
            mes("2026-01-05", 11)
        )
    }

    @Test
    fun `dia de inicio 1 devolve o mes civil`() {
        assertEquals(
            LocalDate.parse("2026-10-01") to LocalDate.parse("2026-10-31"),
            mes("2026-10-20", 1)
        )
        assertEquals(
            LocalDate.parse("2026-02-01") to LocalDate.parse("2026-02-28"),
            mes("2026-02-10", 1)
        )
    }

    @Test
    fun `dia de inicio maior que o mes e ajustado ao ultimo dia do mes`() {
        assertEquals(
            LocalDate.parse("2026-02-28") to LocalDate.parse("2026-03-30"),
            mes("2026-03-10", 31)
        )
    }

    @Test
    fun `o proprio dia de inicio abre o mes de RH`() {
        assertEquals(
            LocalDate.parse("2026-10-11") to LocalDate.parse("2026-11-10"),
            mes("2026-10-11", 11)
        )
        assertEquals(LocalDate.parse("2026-09-11"), mesRhDoDia(LocalDate.parse("2026-10-10"), 11).dataInicio)
    }
}
