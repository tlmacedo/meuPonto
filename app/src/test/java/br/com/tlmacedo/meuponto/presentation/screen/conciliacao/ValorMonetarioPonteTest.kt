package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ponte texto ↔ centavos do campo de moeda padrão (simulação de pagamento). */
class ValorMonetarioPonteTest {

    @Test
    fun `ida e volta preserva o valor digitado`() {
        assertEquals(123_456L, ValorMonetario.centavosDoTexto("1.234,56"))
        assertEquals("1.234,56", ValorMonetario.textoDosCentavos(123_456L))
        assertEquals(0L, ValorMonetario.centavosDoTexto("0,00"))
    }

    @Test
    fun `vazio ou ilegivel vira campo vazio`() {
        assertNull(ValorMonetario.centavosDoTexto(""))
        assertNull(ValorMonetario.centavosDoTexto("abc"))
        assertEquals("", ValorMonetario.textoDosCentavos(null))
    }

    @Test
    fun `valor acima do teto continua visivel no campo, mas segue invalido`() {
        // O campo tem de mostrar o que o usuário digitou junto do erro; a validade é de analisar().
        assertEquals(1_000_000_100L, ValorMonetario.centavosDoTexto("10.000.001,00"))
        assertNull(ValorMonetario.analisar("10.000.001,00", permitirZero = true))
    }
}
