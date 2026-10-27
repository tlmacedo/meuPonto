package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Emprego
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** [comLimiteDoEmprego]: a janela carregada nunca fica invertida. */
class HistoryEstadoJanelaTest {

    private val hoje = LocalDate.of(2026, 10, 26)

    private fun emprego(admissao: LocalDate?) = mockk<Emprego>(relaxed = true) {
        every { dataInicioTrabalho } returns admissao
    }

    @Test
    fun `admissao depois da janela saltada para o passado reposiciona a janela no limite`() {
        val estado = HistoryUiState(
            mesMaisAntigoCarregado = YearMonth.of(2023, 3),
            mesMaisRecenteCarregado = YearMonth.of(2023, 5)
        )

        val novo = estado.comLimiteDoEmprego(emprego(LocalDate.of(2024, 6, 10)), hoje)

        assertTrue(novo.mesMaisAntigoCarregado <= novo.mesMaisRecenteCarregado)
        assertEquals(novo.mesMaisAntigoPermitido, novo.mesMaisAntigoCarregado)
        assertTrue(novo.mesesCarregados.isNotEmpty())
    }

    @Test
    fun `admissao antes da janela mantem a janela`() {
        val estado = HistoryUiState(
            mesMaisAntigoCarregado = YearMonth.of(2026, 8),
            mesMaisRecenteCarregado = YearMonth.of(2026, 10)
        )

        val novo = estado.comLimiteDoEmprego(emprego(LocalDate.of(2020, 1, 10)), hoje)

        assertEquals(YearMonth.of(2026, 8), novo.mesMaisAntigoCarregado)
        assertEquals(YearMonth.of(2026, 10), novo.mesMaisRecenteCarregado)
    }
}
