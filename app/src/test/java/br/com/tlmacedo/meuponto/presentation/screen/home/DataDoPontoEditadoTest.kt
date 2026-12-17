package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Ponto
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** C-62: editar um ponto batido depois da meia-noite não pode trazê-lo de volta um dia. */
class DataDoPontoEditadoTest {
    private val jornada = LocalDate.of(2026, 12, 15)

    private fun ponto(real: LocalDateTime) =
        Ponto(id = 1, empregoId = 1, dataHora = real, horaConsiderada = real.toLocalTime(), data = jornada)

    @Test
    fun `ponto do dia seguinte continua no dia seguinte`() {
        val saida = ponto(jornada.plusDays(1).atTime(0, 33))
        assertEquals(jornada.plusDays(1).atTime(0, 40), dataHoraEditada(saida, LocalTime.of(0, 40)))
    }

    @Test
    fun `ponto do proprio dia continua nele`() {
        val entrada = ponto(jornada.atTime(8, 0))
        assertEquals(jornada.atTime(8, 5), dataHoraEditada(entrada, LocalTime.of(8, 5)))
    }

    @Test
    fun `mudar a data leva a jornada junto, mantendo a virada`() {
        val saida = ponto(jornada.plusDays(1).atTime(0, 33))
        assertEquals(jornada.plusDays(2), jornadaAposEdicao(saida, jornada.plusDays(3)))
        assertEquals(jornada.plusDays(2), jornadaAposEdicao(ponto(jornada.atTime(8, 0)), jornada.plusDays(2)))
    }

    @Test
    fun `corrigir a hora para antes da meia-noite volta um dia`() {
        val saida = ponto(jornada.plusDays(1).atTime(0, 5))
        assertEquals(jornada.atTime(23, 55), dataHoraEditada(saida, LocalTime.of(23, 55)))
    }

    @Test
    fun `sem mudar a data a jornada gravada nao muda`() {
        val antigo = ponto(jornada.minusDays(1).atTime(8, 0))
        assertEquals(jornada, jornadaAposEdicao(antigo, antigo.dataReal))
    }
}
