package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PeriodoCicloBancoTest {

    private fun versao(
        habilitado: Boolean = true,
        inicio: LocalDate? = LocalDate.of(2026, 3, 1),
        dias: Int = 0,
        semanas: Int = 0,
        meses: Int = 0,
        anos: Int = 0
    ) = VersaoJornada(
        empregoId = 1,
        dataInicio = LocalDate.of(2025, 1, 1),
        bancoHorasHabilitado = habilitado,
        periodoBancoDias = dias,
        periodoBancoSemanas = semanas,
        periodoBancoMeses = meses,
        periodoBancoAnos = anos,
        dataInicioCicloBancoAtual = inicio
    )

    private fun p(ini: LocalDate, fim: LocalDate) = PeriodoCicloBanco(ini, fim)

    @Test
    fun `sem banco de horas devolve null`() {
        assertNull(periodoDoCicloBanco(LocalDate.of(2026, 3, 10), versao(habilitado = false, meses = 3)))
        assertNull(periodoDoCicloBanco(LocalDate.of(2026, 3, 10), versao(meses = 0)))
    }

    @Test
    fun `data dentro do ciclo atual devolve o ciclo atual`() {
        val r = periodoDoCicloBanco(LocalDate.of(2026, 4, 15), versao(meses = 3))
        assertEquals(p(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 5, 31)), r)
    }

    @Test
    fun `bordas do ciclo atual pertencem a ele`() {
        val v = versao(meses = 3)
        val esperado = p(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 5, 31))
        assertEquals(esperado, periodoDoCicloBanco(LocalDate.of(2026, 3, 1), v))
        assertEquals(esperado, periodoDoCicloBanco(LocalDate.of(2026, 5, 31), v))
    }

    @Test
    fun `data antes do ciclo atual sintetiza o ciclo anterior nas bordas`() {
        val v = versao(meses = 3)
        val anterior = p(LocalDate.of(2025, 12, 1), LocalDate.of(2026, 2, 28))
        assertEquals(anterior, periodoDoCicloBanco(LocalDate.of(2026, 2, 28), v))
        assertEquals(anterior, periodoDoCicloBanco(LocalDate.of(2025, 12, 1), v))
        // um dia antes do início do anterior cai no ciclo anterior a ele
        assertEquals(
            p(LocalDate.of(2025, 9, 1), LocalDate.of(2025, 11, 30)),
            periodoDoCicloBanco(LocalDate.of(2025, 11, 30), v)
        )
    }

    @Test
    fun `data no futuro devolve o ciclo seguinte`() {
        val v = versao(meses = 3)
        assertEquals(
            p(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 31)),
            periodoDoCicloBanco(LocalDate.of(2026, 6, 1), v)
        )
        assertEquals(
            p(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 11, 30)),
            periodoDoCicloBanco(LocalDate.of(2026, 10, 20), v)
        )
    }

    @Test
    fun `periodo em semanas`() {
        val v = versao(inicio = LocalDate.of(2026, 3, 2), semanas = 2)
        assertEquals(
            p(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 15)),
            periodoDoCicloBanco(LocalDate.of(2026, 3, 10), v)
        )
        assertEquals(
            p(LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 29)),
            periodoDoCicloBanco(LocalDate.of(2026, 3, 16), v)
        )
        assertEquals(
            p(LocalDate.of(2026, 2, 16), LocalDate.of(2026, 3, 1)),
            periodoDoCicloBanco(LocalDate.of(2026, 3, 1), v)
        )
    }

    @Test
    fun `periodo em dias e em anos`() {
        assertEquals(
            p(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 30)),
            periodoDoCicloBanco(LocalDate.of(2026, 3, 30), versao(dias = 30))
        )
        assertEquals(
            p(LocalDate.of(2025, 3, 1), LocalDate.of(2026, 2, 28)),
            periodoDoCicloBanco(LocalDate.of(2025, 8, 1), versao(anos = 1))
        )
    }

    @Test
    fun `equivale ao ciclo que os graficos produziam`() {
        // Ciclo trimestral iniciado em 01/03/2026, data de referência 20/01/2026 (retroativo)
        val r = periodoDoCicloBanco(LocalDate.of(2026, 1, 20), versao(meses = 3))
        assertEquals(LocalDate.of(2025, 12, 1), r?.dataInicio)
        assertEquals(LocalDate.of(2026, 2, 28), r?.dataFim)
    }

    @Test
    fun `sem data de inicio do ciclo devolve null`() {
        assertNull(periodoDoCicloBanco(LocalDate.of(2026, 3, 10), versao(inicio = null, meses = 3)))
    }
}
