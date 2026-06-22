package br.com.tlmacedo.meuponto.domain.mapper

import br.com.tlmacedo.meuponto.domain.model.Ponto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class PontoIntervaloMapperDiaSeguinteTest {

    @Test
    fun `turno que atravessa meia noite deve calcular duracao pela dataHora real`() {
        val dataCompetencia = LocalDate.of(2026, 6, 18)

        val entrada = ponto(
            dataCompetencia = dataCompetencia,
            dataHora = LocalDateTime.of(2026, 6, 18, 20, 0)
        )

        val saidaDiaSeguinte = ponto(
            dataCompetencia = dataCompetencia,
            dataHora = LocalDateTime.of(2026, 6, 19, 4, 35)
        )

        val resultado = listOf(
            entrada,
            saidaDiaSeguinte
        ).toIntervalosPonto()

        assertEquals(1, resultado.size)
        assertFalse(resultado[0].aberto)
        assertNotNull(resultado[0].saida)

        assertEquals(dataCompetencia, resultado[0].entrada.data)
        assertEquals(dataCompetencia, resultado[0].saida?.data)
        assertEquals(LocalDate.of(2026, 6, 19), resultado[0].saida?.dataReal)

        assertEquals(515, resultado[0].duracaoTurnoMinutos)
    }

    @Test
    fun `saida do dia seguinte deve continuar no mesmo ciclo e depois da entrada`() {
        val dataCompetencia = LocalDate.of(2026, 6, 18)

        val pontos = listOf(
            ponto(
                dataCompetencia = dataCompetencia,
                dataHora = LocalDateTime.of(2026, 6, 18, 18, 0)
            ),
            ponto(
                dataCompetencia = dataCompetencia,
                dataHora = LocalDateTime.of(2026, 6, 19, 4, 35)
            )
        )

        val resultado = pontos.toIntervalosPonto()

        assertEquals(LocalDateTime.of(2026, 6, 18, 18, 0), resultado[0].entrada.dataHora)
        assertEquals(LocalDateTime.of(2026, 6, 19, 4, 35), resultado[0].saida?.dataHora)
    }

    private fun ponto(
        dataCompetencia: LocalDate,
        dataHora: LocalDateTime
    ): Ponto {
        return Ponto(
            empregoId = 1L,
            data = dataCompetencia,
            dataHora = dataHora,
            horaConsiderada = dataHora.toLocalTime()
        )
    }
}
