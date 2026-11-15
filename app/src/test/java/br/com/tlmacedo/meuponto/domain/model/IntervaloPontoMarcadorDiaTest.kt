package br.com.tlmacedo.meuponto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * CHM-20261114-6DC1A4B5: o ponto batido após a meia-noite continua exibindo a
 * hora real (00:33), com marcação de que já é o dia seguinte ao do turno.
 */
class IntervaloPontoMarcadorDiaTest {

    private val competencia = LocalDate.of(2026, 10, 15)

    private fun ponto(id: Long, dataHora: LocalDateTime) = Ponto(
        id = id, empregoId = 1L, dataHora = dataHora,
        horaConsiderada = dataHora.toLocalTime(), data = competencia
    )

    @Test
    fun `saida apos a meia-noite mostra a hora real com marcador de dia seguinte`() {
        val intervalo = IntervaloPonto(
            entrada = ponto(1, LocalDateTime.of(2026, 10, 15, 13, 27)),
            saida = ponto(2, LocalDateTime.of(2026, 10, 16, 0, 33))
        )

        assertEquals(1, intervalo.saida!!.diasAposCompetencia)
        assertEquals("00:33 +1", intervalo.formatarHoraSaidaComDia())
    }

    @Test
    fun `saida no mesmo dia da competencia nao recebe marcador`() {
        val intervalo = IntervaloPonto(
            entrada = ponto(1, LocalDateTime.of(2026, 10, 15, 8, 23)),
            saida = ponto(2, LocalDateTime.of(2026, 10, 15, 12, 27))
        )

        assertEquals(0, intervalo.saida!!.diasAposCompetencia)
        assertEquals("12:27", intervalo.formatarHoraSaidaComDia())
    }

    @Test
    fun `turno aberto nao tem hora de saida`() {
        val intervalo = IntervaloPonto(
            entrada = ponto(1, LocalDateTime.of(2026, 10, 15, 8, 23)),
            saida = null
        )

        assertNull(intervalo.formatarHoraSaidaComDia())
        assertEquals(LocalTime.of(8, 23), intervalo.entrada.hora)
    }
}
