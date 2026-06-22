package br.com.tlmacedo.meuponto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PontoDiaSeguinteTest {

    @Test
    fun `ponto do dia seguinte deve preservar data de competencia e data real`() {
        val dataCompetencia = LocalDate.of(2026, 6, 18)
        val dataHoraReal = LocalDateTime.of(2026, 6, 19, 4, 35)

        val ponto = Ponto(
            empregoId = 1L,
            dataHora = dataHoraReal,
            data = dataCompetencia,
            horaConsiderada = LocalTime.of(4, 35)
        )

        assertEquals(dataCompetencia, ponto.data)
        assertEquals(LocalDate.of(2026, 6, 19), ponto.dataReal)
        assertEquals(LocalTime.of(4, 35), ponto.hora)
        assertEquals(dataHoraReal, ponto.dataHora)
    }

    @Test
    fun `dataHoraEfetiva deve usar data real quando ponto pertence ao ciclo anterior`() {
        val dataCompetencia = LocalDate.of(2026, 6, 18)

        val ponto = Ponto(
            empregoId = 1L,
            dataHora = LocalDateTime.of(2026, 6, 19, 4, 35),
            data = dataCompetencia,
            horaConsiderada = LocalTime.of(4, 30)
        )

        assertEquals(
            LocalDateTime.of(2026, 6, 19, 4, 30),
            ponto.dataHoraEfetiva
        )
    }

    @Test
    fun `ponto normal continua usando data real como competencia por padrao`() {
        val dataHora = LocalDateTime.of(2026, 6, 18, 8, 0)

        val ponto = Ponto(
            empregoId = 1L,
            dataHora = dataHora,
            horaConsiderada = LocalTime.of(8, 0)
        )

        assertEquals(LocalDate.of(2026, 6, 18), ponto.data)
        assertEquals(LocalDate.of(2026, 6, 18), ponto.dataReal)
    }
}
