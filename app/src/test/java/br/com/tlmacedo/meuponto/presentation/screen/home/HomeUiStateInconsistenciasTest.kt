package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomeUiStateInconsistenciasTest {

    @Test
    fun `inconsistencia nao resolvida aparece do dia dela ate o dia selecionado sem passar de hoje`() {
        val hoje = LocalDate.now()
        val dataInconsistencia = hoje.minusDays(2)
        val dataSelecionadaPosterior = hoje.minusDays(1)

        val state = HomeUiState(
            dataSelecionada = dataSelecionadaPosterior,
            pendenciasGerais = listOf(
                pendencia(dataInconsistencia)
            )
        )

        assertEquals(
            listOf(dataInconsistencia),
            state.inconsistenciasHome.map { it.first }
        )
    }

    @Test
    fun `inconsistencia nao aparece em dia anterior ao dia dela`() {
        val hoje = LocalDate.now()
        val dataSelecionadaAnterior = hoje.minusDays(2)
        val dataInconsistenciaPosterior = hoje.minusDays(1)

        val state = HomeUiState(
            dataSelecionada = dataSelecionadaAnterior,
            pendenciasGerais = listOf(
                pendencia(dataInconsistenciaPosterior)
            )
        )

        assertTrue(state.inconsistenciasHome.isEmpty())
    }

    @Test
    fun `inconsistencia justificada aparece somente no proprio dia`() {
        val hoje = LocalDate.now()
        val dataInconsistencia = hoje.minusDays(2)
        val dataPosterior = hoje.minusDays(1)

        val stateDiaPosterior = HomeUiState(
            dataSelecionada = dataPosterior,
            pendenciasGerais = listOf(
                pendencia(
                    data = dataInconsistencia,
                    temJustificativa = true
                )
            )
        )

        assertTrue(stateDiaPosterior.inconsistenciasHome.isEmpty())

        val stateProprioDia = HomeUiState(
            dataSelecionada = dataInconsistencia,
            pendenciaDiaSelecionado = pendencia(
                data = dataInconsistencia,
                temJustificativa = true
            ),
            pendenciasGerais = listOf(
                pendencia(
                    data = dataInconsistencia,
                    temJustificativa = true
                )
            )
        )

        assertEquals(
            listOf(dataInconsistencia),
            stateProprioDia.inconsistenciasHome.map { it.first }
        )
    }

    @Test
    fun `inconsistencia resolvida nao aparece quando nao existe pendencia`() {
        val hoje = LocalDate.now()

        val state = HomeUiState(
            dataSelecionada = hoje,
            pendenciaDiaSelecionado = null,
            pendenciasGerais = emptyList()
        )

        assertTrue(state.inconsistenciasHome.isEmpty())
    }

    private fun pendencia(
        data: LocalDate,
        temJustificativa: Boolean = false,
        inconsistencia: Inconsistencia = Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
    ): PendenciaDia {
        return PendenciaDia(
            data = data,
            inconsistencias = listOf(
                InconsistenciaDetectada(inconsistencia)
            ),
            quantidadePontos = 4,
            temJustificativa = temJustificativa,
            isHoje = data == LocalDate.now()
        )
    }
}
