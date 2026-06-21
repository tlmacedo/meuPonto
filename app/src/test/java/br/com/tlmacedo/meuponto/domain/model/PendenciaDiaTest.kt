package br.com.tlmacedo.meuponto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

class PendenciaDiaTest {

    @Test
    fun `dia justificado nao deve ser pendente de justificativa`() {
        val pendencia = PendenciaDia(
            data = LocalDate.of(2026, 6, 17),
            inconsistencias = listOf(
                InconsistenciaDetectada(
                    Inconsistencia.JORNADA_EXCEDIDA_10H
                )
            ),
            quantidadePontos = 6,
            temJustificativa = true,
            isHoje = false
        )

        assertEquals(StatusDiaPonto.INFO, pendencia.status)
        assertEquals(0, pendencia.totalPendentes)
        assertFalse(pendencia.temPendencias)
    }

    @Test
    fun `dia sem justificativa continua pendente quando possui inconsistencia pendente`() {
        val pendencia = PendenciaDia(
            data = LocalDate.of(2026, 6, 17),
            inconsistencias = listOf(
                InconsistenciaDetectada(
                    Inconsistencia.JORNADA_EXCEDIDA_10H
                )
            ),
            quantidadePontos = 6,
            temJustificativa = false,
            isHoje = false
        )

        assertEquals(
            StatusDiaPonto.PENDENTE_JUSTIFICATIVA,
            pendencia.status
        )
        assertEquals(1, pendencia.totalPendentes)
    }

    @Test
    fun `deve preservar texto da justificativa registrada`() {
        val pendencia = PendenciaDia(
            data = LocalDate.of(2026, 6, 17),
            inconsistencias = listOf(
                InconsistenciaDetectada(
                    Inconsistencia.JORNADA_EXCEDIDA_10H
                )
            ),
            quantidadePontos = 6,
            temJustificativa = true,
            justificativa = "Autorizado pelo gestor.",
            isHoje = false
        )

        assertEquals("Autorizado pelo gestor.", pendencia.justificativa)
        assertEquals(StatusDiaPonto.INFO, pendencia.status)
    }

}
