package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ResumoDiaTest {

    private val data = LocalDate.of(2024, 6, 10)

    @Test
    fun `dia normal sem ponto tem saldo zero`() {
        val resumo = ResumoDia(data = data, jornadaPrevistaMinutos = 480)

        assertEquals(0, resumo.saldoDiaMinutos)
        assertEquals(StatusDiaResumo.SEM_REGISTRO, resumo.status)
    }

    @Test
    fun `dia normal com ponto parcial continua negativo`() {
        val resumo = ResumoDia(
            data = data,
            entrada = LocalTime.of(8, 0),
            jornadaPrevistaMinutos = 480
        )

        assertEquals(-480, resumo.saldoDiaMinutos)
    }
}
