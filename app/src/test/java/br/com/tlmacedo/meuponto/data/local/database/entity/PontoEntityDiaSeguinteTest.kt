package br.com.tlmacedo.meuponto.data.local.database.entity

import br.com.tlmacedo.meuponto.domain.model.Ponto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PontoEntityDiaSeguinteTest {

    @Test
    fun `toEntity deve preservar data de competencia diferente da data real`() {
        val dataCompetencia = LocalDate.of(2026, 6, 18)
        val dataHoraReal = LocalDateTime.of(2026, 6, 19, 4, 35)

        val ponto = Ponto(
            empregoId = 1L,
            dataHora = dataHoraReal,
            data = dataCompetencia,
            horaConsiderada = LocalTime.of(4, 35)
        )

        val entity = ponto.toEntity()

        assertEquals(dataCompetencia, entity.data)
        assertEquals(dataHoraReal, entity.dataHora)
        assertEquals(LocalTime.of(4, 35), entity.hora)
    }

    @Test
    fun `toDomain deve restaurar data de competencia e data real`() {
        val entity = PontoEntity(
            id = 10L,
            empregoId = 1L,
            data = LocalDate.of(2026, 6, 18),
            hora = LocalTime.of(4, 35),
            dataHora = LocalDateTime.of(2026, 6, 19, 4, 35),
            horaConsiderada = LocalTime.of(4, 35)
        )

        val ponto = entity.toDomain()

        assertEquals(LocalDate.of(2026, 6, 18), ponto.data)
        assertEquals(LocalDate.of(2026, 6, 19), ponto.dataReal)
        assertEquals(LocalDateTime.of(2026, 6, 19, 4, 35), ponto.dataHora)
    }
}
