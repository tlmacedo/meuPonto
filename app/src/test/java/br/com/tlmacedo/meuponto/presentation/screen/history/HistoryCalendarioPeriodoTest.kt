package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate

/** Período que o calendário do Histórico destaca: o mesmo do resumo do cabeçalho. */
class HistoryCalendarioPeriodoTest {

    private val versaoComBanco = VersaoJornada(
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        diaInicioFechamentoRH = 11,
        bancoHorasHabilitado = true,
        periodoBancoMeses = 3,
        dataInicioCicloBancoAtual = LocalDate.of(2026, 10, 1)
    )

    private fun estado(dia: LocalDate, porCiclo: Boolean = false) = HistoryUiState(
        diaInicioFechamento = 11,
        diaVisivel = dia,
        resumoPorCiclo = porCiclo,
        bancoHorasHabilitado = true,
        versaoCiclo = versaoComBanco
    )

    @Test
    fun `modo Mes de RH destaca o mes de RH do dia visivel`() {
        val periodo = periodoDestacadoDoCalendario(estado(LocalDate.of(2026, 10, 25)))

        assertEquals(PeriodoHistorico(LocalDate.of(2026, 10, 11), LocalDate.of(2026, 11, 10), 11), periodo)
    }

    @Test
    fun `modo Ciclo com banco destaca o ciclo do banco`() {
        val periodo = periodoDestacadoDoCalendario(estado(LocalDate.of(2026, 10, 25), porCiclo = true))

        assertEquals(LocalDate.of(2026, 10, 1), periodo?.dataInicio)
        assertEquals(LocalDate.of(2026, 12, 31), periodo?.dataFim)
    }

    @Test
    fun `o periodo muda quando o dia visivel cruza para outro mes de RH`() {
        val outubro = periodoDestacadoDoCalendario(estado(LocalDate.of(2026, 10, 25)))
        val novembro = periodoDestacadoDoCalendario(estado(LocalDate.of(2026, 11, 12)))

        assertNotEquals(outubro, novembro)
        assertEquals(LocalDate.of(2026, 11, 11), novembro?.dataInicio)
    }

    @Test
    fun `dias do mesmo mes de RH dao periodos iguais`() {
        assertEquals(
            periodoDestacadoDoCalendario(estado(LocalDate.of(2026, 10, 12))),
            periodoDestacadoDoCalendario(estado(LocalDate.of(2026, 11, 9)))
        )
    }
}
