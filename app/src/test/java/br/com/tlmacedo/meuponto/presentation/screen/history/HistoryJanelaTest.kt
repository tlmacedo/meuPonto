package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

/** Invariante da janela de meses: o mais antigo nunca passa do mais recente (review do PR #100, item D). */
class HistoryJanelaTest {

    private val ultimo = YearMonth.of(2027, 10)
    private val janela = JanelaMeses(YearMonth.of(2026, 8), YearMonth.of(2026, 10))

    @Test
    fun `salto longo com primeiro permitido depois do alvo nunca inverte a janela`() {
        val alvos = listOf(YearMonth.of(2020, 1), YearMonth.of(2024, 3), YearMonth.of(2024, 5))
        val primeiro = YearMonth.of(2024, 6)

        alvos.forEach { alvo ->
            val nova = janela.incluindo(alvo, ultimo, primeiro)
            assertTrue("alvo $alvo: $nova", nova.maisAntigo <= nova.maisRecente)
            assertTrue("janela abaixo do limite: $nova", nova.maisAntigo >= primeiro)
        }
    }

    @Test
    fun `salto curto antes do limite tambem respeita o primeiro permitido`() {
        val nova = janela.incluindo(YearMonth.of(2026, 5), ultimo, YearMonth.of(2026, 7))

        assertEquals(YearMonth.of(2026, 7), nova.maisAntigo)
        assertEquals(YearMonth.of(2026, 10), nova.maisRecente)
    }

    @Test
    fun `salto longo dentro do limite continua ao redor do alvo`() {
        val nova = janela.incluindo(YearMonth.of(2024, 3), ultimo, YearMonth.of(2023, 1))

        assertEquals(YearMonth.of(2024, 2), nova.maisAntigo)
        assertEquals(YearMonth.of(2024, 4), nova.maisRecente)
    }

    @Test
    fun `janela invertida e recusada com mensagem clara`() {
        val erro = assertThrows(IllegalArgumentException::class.java) {
            JanelaMeses(YearMonth.of(2026, 10), YearMonth.of(2026, 8))
        }
        assertTrue(erro.message!!.contains("mais antigo"))
    }
}
