package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class HomeUiStateDiaSeguinteVisualTest {

    @Test
    fun `trabalhado visual deve somar turno que termina no dia seguinte`() {
        val dataCompetencia = LocalDate.of(2026, 6, 18)

        val state = HomeUiState(
            dataSelecionada = dataCompetencia,
            resumoDia = ResumoDia(
                data = dataCompetencia,
                jornadaPrevistaMinutos = 492
            ),
            pontosHoje = listOf(
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 18, 8, 7)),
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 18, 13, 7)),
                ponto(
                    dataCompetencia = dataCompetencia,
                    dataHora = LocalDateTime.of(2026, 6, 18, 14, 19),
                    horaConsiderada = LocalTime.of(14, 7)
                ),
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 18, 17, 47)),
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 18, 20, 0)),
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 19, 4, 35))
            )
        )

        /*
         * 08:07 -> 13:07 = 05h00
         * 14:07 -> 17:47 = 03h40
         * 20:00 -> 04:35 do dia seguinte = 08h35
         * Total = 17h15 = 1035 minutos
         */
        assertEquals(1035, state.horasTrabalhadasDiaVisualMinutos)
    }

    @Test
    fun `trabalhado visual deve manter comportamento normal no mesmo dia`() {
        val dataCompetencia = LocalDate.of(2026, 6, 18)

        val state = HomeUiState(
            dataSelecionada = dataCompetencia,
            resumoDia = ResumoDia(
                data = dataCompetencia,
                jornadaPrevistaMinutos = 480
            ),
            pontosHoje = listOf(
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 18, 8, 0)),
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 18, 12, 0)),
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 18, 13, 0)),
                ponto(dataCompetencia, LocalDateTime.of(2026, 6, 18, 17, 0))
            )
        )

        assertEquals(480, state.horasTrabalhadasDiaVisualMinutos)
    }

    private fun ponto(
        dataCompetencia: LocalDate,
        dataHora: LocalDateTime,
        horaConsiderada: LocalTime = dataHora.toLocalTime()
    ): Ponto {
        return Ponto(
            empregoId = 1L,
            data = dataCompetencia,
            dataHora = dataHora,
            horaConsiderada = horaConsiderada
        )
    }
}
