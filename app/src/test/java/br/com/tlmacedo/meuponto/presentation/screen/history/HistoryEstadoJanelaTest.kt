package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Emprego
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            janelaPedida = JanelaMeses(YearMonth.of(2023, 3), YearMonth.of(2023, 5))
        )

        val novo = estado.comLimiteDoEmprego(emprego(LocalDate.of(2024, 6, 10)), hoje)

        assertTrue(novo.janelaPedida.maisAntigo <= novo.janelaPedida.maisRecente)
        assertEquals(novo.mesMaisAntigoPermitido, novo.janelaPedida.maisAntigo)
        assertTrue(novo.mesesCarregados.isNotEmpty())
    }

    @Test
    fun `admissao antes da janela mantem a janela`() {
        val estado = HistoryUiState(
            janelaPedida = JanelaMeses(YearMonth.of(2026, 8), YearMonth.of(2026, 10))
        )

        val novo = estado.comLimiteDoEmprego(emprego(LocalDate.of(2020, 1, 10)), hoje)

        assertEquals(YearMonth.of(2026, 8), novo.janelaPedida.maisAntigo)
        assertEquals(YearMonth.of(2026, 10), novo.janelaPedida.maisRecente)
    }

    @Test
    fun `carregandoJanela e verdadeiro quando pedida difere da recebida e falso apos comDadosDaJanela`() {
        val pedida = JanelaMeses(YearMonth.of(2026, 7), YearMonth.of(2026, 10))
        val estado = HistoryUiState(
            janelaPedida = pedida,
            janelaRecebida = JanelaMeses(YearMonth.of(2026, 8), YearMonth.of(2026, 10))
        )
        assertTrue(estado.carregandoJanela)

        val dados = CargaHistorico(ResultadoDiasHistorico(emptyList(), emptyMap(), ResumoPeriodo(), emptyList(), emptyList()), saldoInicial = null)
        val novo = estado.comDadosDaJanela(dados, pedida)

        assertEquals(pedida, novo.janelaRecebida)
        assertFalse(novo.carregandoJanela)
    }

    @Test
    fun `comErroDaJanela iguala a pedida a recebida`() {
        val recebida = JanelaMeses(YearMonth.of(2026, 8), YearMonth.of(2026, 10))
        val estado = HistoryUiState(
            janelaPedida = JanelaMeses(YearMonth.of(2026, 6), YearMonth.of(2026, 10)),
            janelaRecebida = recebida,
            mesMaisAntigoPermitido = YearMonth.of(2020, 1)
        )

        val novo = estado.comErroDaJanela("falha")

        assertEquals(recebida, novo.janelaPedida)
        assertEquals(recebida, novo.janelaRecebida)
        assertFalse(novo.carregandoJanela)
    }

    @Test
    fun `paraNovoEmprego reinicia pedida e recebida`() {
        val estado = HistoryUiState(
            janelaPedida = JanelaMeses(YearMonth.of(2024, 1), YearMonth.of(2024, 3)),
            janelaRecebida = JanelaMeses(YearMonth.of(2024, 2), YearMonth.of(2024, 3))
        )

        val novo = estado.paraNovoEmprego(hoje)

        assertEquals(estadoInicial(hoje).janelaPedida, novo.janelaPedida)
        assertEquals(novo.janelaPedida, novo.janelaRecebida)
    }
}
