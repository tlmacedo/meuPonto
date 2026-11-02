package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** [diaRepresentativo] e [HistoryUiState.podeAvancarMes] dependem só do "hoje" recebido. */
class HistoryRelogioTest {

    private val hoje = LocalDate.of(2026, 10, 25)

    @Test
    fun `diaRepresentativo do mes de hoje e o proprio hoje`() {
        assertEquals(hoje, diaRepresentativo(YearMonth.of(2026, 10), hoje))
    }

    @Test
    fun `diaRepresentativo dos demais meses e o dia 15`() {
        assertEquals(LocalDate.of(2026, 8, 15), diaRepresentativo(YearMonth.of(2026, 8), hoje))
        assertEquals(LocalDate.of(2027, 1, 15), diaRepresentativo(YearMonth.of(2027, 1), hoje))
    }

    @Test
    fun `podeAvancarMes para um ano depois do mes de hoje`() {
        val ultimo = YearMonth.from(hoje).plusYears(LIMITE_FUTURO_ANOS)
        assertEquals(true, HistoryUiState(janelaPedida = JanelaMeses(ultimo.minusMonths(1), ultimo.minusMonths(1))).podeAvancarMes(hoje))
        assertEquals(false, HistoryUiState(janelaPedida = JanelaMeses(ultimo, ultimo)).podeAvancarMes(hoje))
    }
}
