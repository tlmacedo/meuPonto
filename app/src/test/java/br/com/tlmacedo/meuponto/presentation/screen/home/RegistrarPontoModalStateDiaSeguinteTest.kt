package br.com.tlmacedo.meuponto.presentation.screen.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class RegistrarPontoModalStateDiaSeguinteTest {

    @Test
    fun `modal deve identificar ponto do dia seguinte`() {
        val state = RegistrarPontoModalState(
            dataCompetencia = LocalDate.of(2026, 6, 18),
            dataHora = LocalDateTime.of(2026, 6, 19, 4, 35)
        )

        assertTrue(state.isDiaSeguinte)
    }

    @Test
    fun `modal nao deve marcar dia seguinte quando data real e competencia sao iguais`() {
        val state = RegistrarPontoModalState(
            dataCompetencia = LocalDate.of(2026, 6, 18),
            dataHora = LocalDateTime.of(2026, 6, 18, 23, 10)
        )

        assertFalse(state.isDiaSeguinte)
    }
}
