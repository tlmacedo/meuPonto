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
    fun `dia de inicio acima de 28 e ajustado a 28 como no PeriodoRH`() {
        assertEquals(
            LocalDate.parse("2026-02-28") to LocalDate.parse("2026-03-27"),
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

    // Rótulo do cabeçalho fixo (Task 11b): sempre "dd/MM a dd/MM" do mês de RH.
    private fun rotulo(data: String, diaInicio: Int) = mesRhDoDia(LocalDate.parse(data), diaInicio).rotuloIntervalo(recursosHistorico)

    @Test
    fun `rotulo do intervalo com inicio no dia 1 e o mes civil`() {
        assertEquals("01/10 a 31/10", rotulo("2026-10-15", 1))
    }

    @Test
    fun `rotulo do intervalo com inicio no dia 11`() {
        assertEquals("11/10 a 10/11", rotulo("2026-10-20", 11))
        assertEquals("11/11 a 10/12", rotulo("2026-11-15", 11))
    }

    @Test
    fun `rotulo do intervalo na virada de ano`() {
        assertEquals("11/12 a 10/01", rotulo("2026-12-20", 11))
    }

    @Test
    fun `nome do mes de RH vem do mes em que ele comeca`() {
        assertEquals("Outubro de 2026", mesRhDoDia(LocalDate.parse("2026-11-05"), 11).nomeDoMes())
    }
}
