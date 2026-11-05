package br.com.tlmacedo.meuponto.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Formato da linha do banco: parênteses até 99h59; acima disso sem parênteses (nunca cortado). */
class TextoBancoDaCelulaTest {
    @Test fun `99h59 mantem parenteses`() = assertEquals("(+99h59)", textoBancoDaCelula(99 * 60 + 59))
    @Test fun `100h05 omite parenteses`() = assertEquals("+100h05", textoBancoDaCelula(100 * 60 + 5))
    @Test fun `negativo 99h59 mantem parenteses`() = assertEquals("(-99h59)", textoBancoDaCelula(-(99 * 60 + 59)))
    @Test fun `negativo 100h05 omite parenteses`() = assertEquals("-100h05", textoBancoDaCelula(-(100 * 60 + 5)))
    @Test fun `zero`() = assertEquals("(+0h00)", textoBancoDaCelula(0))
}
