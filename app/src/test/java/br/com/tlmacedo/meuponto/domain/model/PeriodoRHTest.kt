package br.com.tlmacedo.meuponto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PeriodoRHTest {

    @Test
    fun `criarPara deve iniciar no mes atual quando data esta no dia de fechamento ou depois`() {
        val periodo = PeriodoRH.criarPara(
            dataReferencia = LocalDate.of(2026, 5, 18),
            diaInicioFechamento = 16
        )

        assertEquals(LocalDate.of(2026, 5, 16), periodo.dataInicio)
        assertEquals(LocalDate.of(2026, 6, 15), periodo.dataFim)
        assertEquals(YearMonth.of(2026, 5), periodo.mesReferencia)
    }

    @Test
    fun `criarPara deve voltar ao mes anterior quando data esta antes do fechamento`() {
        val periodo = PeriodoRH.criarPara(
            dataReferencia = LocalDate.of(2026, 5, 15),
            diaInicioFechamento = 16
        )

        assertEquals(LocalDate.of(2026, 4, 16), periodo.dataInicio)
        assertEquals(LocalDate.of(2026, 5, 15), periodo.dataFim)
    }

    @Test
    fun `criarPara deve limitar dia de fechamento entre 1 e 28`() {
        val periodoDiaBaixo = PeriodoRH.criarPara(LocalDate.of(2026, 5, 10), 0)
        val periodoDiaAlto = PeriodoRH.criarPara(LocalDate.of(2026, 5, 30), 31)

        assertEquals(LocalDate.of(2026, 5, 1), periodoDiaBaixo.dataInicio)
        assertEquals(LocalDate.of(2026, 5, 28), periodoDiaAlto.dataInicio)
    }

    @Test
    fun `listarPeriodos deve cobrir intervalo ate data final`() {
        val periodos = PeriodoRH.listarPeriodos(
            dataInicio = LocalDate.of(2026, 1, 20),
            dataFim = LocalDate.of(2026, 3, 1),
            diaInicioFechamento = 16
        )

        assertEquals(2, periodos.size)
        assertEquals(LocalDate.of(2026, 1, 16), periodos.first().dataInicio)
        assertEquals(LocalDate.of(2026, 2, 16), periodos.last().dataInicio)
    }

    @Test
    fun `propriedades formatadas devem usar periodo mes e saldo esperados`() {
        val periodo = PeriodoRH(
            dataInicio = LocalDate.of(2026, 5, 16),
            dataFim = LocalDate.of(2026, 6, 15),
            saldoMinutos = -75
        )

        assertEquals("Maio/2026", periodo.mesReferenciaDescricao)
        assertEquals("16/05/2026 ~ 15/06/2026", periodo.periodoDescricao)
        assertEquals("-01:15", periodo.saldoFormatado)
    }

    @Test
    fun `contemData deve incluir inicio e fim do periodo`() {
        val periodo = PeriodoRH(
            dataInicio = LocalDate.of(2026, 5, 16),
            dataFim = LocalDate.of(2026, 6, 15)
        )

        assertTrue(periodo.contemData(LocalDate.of(2026, 5, 16)))
        assertTrue(periodo.contemData(LocalDate.of(2026, 6, 15)))
        assertFalse(periodo.contemData(LocalDate.of(2026, 5, 15)))
        assertFalse(periodo.contemData(LocalDate.of(2026, 6, 16)))
    }
}
