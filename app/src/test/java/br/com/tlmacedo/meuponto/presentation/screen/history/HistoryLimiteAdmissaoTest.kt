package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Limite da rolagem para trás: (1º dia do mês de admissão) - 30 dias (Onda 1B, Ruling 21). */
class HistoryLimiteAdmissaoTest {

    private val hoje = LocalDate.of(2026, 10, 26)

    @Test
    fun `admissao em 10-11-2021 limita em outubro de 2021`() {
        assertEquals(YearMonth.of(2021, 10), mesMaisAntigoPermitido(LocalDate.of(2021, 11, 10), hoje))
    }

    @Test
    fun `admissao no primeiro dia do mes usa o mes de admissao menos 30 dias`() {
        // 01/01/2022 - 30 dias = 02/12/2021
        assertEquals(YearMonth.of(2021, 12), mesMaisAntigoPermitido(LocalDate.of(2022, 1, 1), hoje))
        // 01/12/2021 - 30 dias = 01/11/2021
        assertEquals(YearMonth.of(2021, 11), mesMaisAntigoPermitido(LocalDate.of(2021, 12, 1), hoje))
    }

    @Test
    fun `o dia da admissao dentro do mes nao muda o limite`() {
        assertEquals(
            mesMaisAntigoPermitido(LocalDate.of(2021, 11, 1), hoje),
            mesMaisAntigoPermitido(LocalDate.of(2021, 11, 30), hoje)
        )
    }

    @Test
    fun `sem admissao o teto e cinco anos antes do mes atual`() {
        assertEquals(YearMonth.of(2021, 10), mesMaisAntigoPermitido(null, hoje))
    }

    @Test
    fun `admissao futura ou posterior a hoje nao passa do mes atual`() {
        assertEquals(YearMonth.of(2026, 10), mesMaisAntigoPermitido(LocalDate.of(2027, 5, 3), hoje))
        // Admissão hoje: vale a regra normal (mês anterior), que já está dentro do passado.
        assertEquals(YearMonth.of(2026, 9), mesMaisAntigoPermitido(LocalDate.of(2026, 10, 26), hoje))
    }

    @Test
    fun `podeVoltarMes so e verdadeiro acima do mes limite`() {
        val limite = YearMonth.of(2021, 10)
        val noLimite = HistoryUiState(janelaPedida = JanelaMeses(limite, limite), mesMaisAntigoPermitido = limite)
        assertEquals(false, noLimite.podeVoltarMes)
        assertEquals(true, noLimite.copy(janelaPedida = JanelaMeses(limite.plusMonths(1), limite.plusMonths(1))).podeVoltarMes)
    }

    @Test
    fun `rotulo do inicio do historico mostra a admissao quando conhecida`() {
        assertEquals(
            "Início do seu histórico · admissão em 11/2021",
            rotuloInicioHistorico(recursosHistorico, LocalDate.of(2021, 11, 10))
        )
        assertEquals("Início do seu histórico", rotuloInicioHistorico(recursosHistorico, null))
    }
}
