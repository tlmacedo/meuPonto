package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Saldo indisponível nunca aparece como "0h00" real: vira "—" (C-12). */
class HistorySaldoIndisponivelTextoTest {

    @Test
    fun `indisponivel devolve traco mesmo com minutos zero`() {
        assertEquals("—", textoSaldoOuTraco(0, indisponivel = true))
        assertEquals("—", textoSaldoOuTraco(null, indisponivel = true))
        assertEquals("—", textoSaldoOuTraco(null, indisponivel = false))
    }

    @Test
    fun `disponivel mantem o formato atual`() {
        assertEquals(90L.minutosParaSaldoFormatado(), textoSaldoOuTraco(90, indisponivel = false))
        assertEquals((-45L).minutosParaSaldoFormatado(), textoSaldoOuTraco(-45, indisponivel = false))
        assertNotEquals("—", textoSaldoOuTraco(0, indisponivel = false))
    }

    @Test
    fun `descricao de acessibilidade e aviso sao os textos combinados`() {
        assertEquals("Saldo indisponível", recursosHistorico.getString(R.string.historico_saldo_indisponivel))
        assertEquals("Não foi possível calcular o saldo inicial.",
            recursosHistorico.getString(R.string.historico_aviso_saldo_inicial)
        )
    }
}
