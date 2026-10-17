package br.com.tlmacedo.meuponto.util.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MascaraCampoTest {

    @Test
    fun `formata moeda em padrao brasileiro`() {
        assertEquals("R$ 0,00", MascaraCampo.formatarMoeda(0))
        assertEquals("R$ 0,01", MascaraCampo.formatarMoeda(1))
        assertEquals("R$ 5.250,00", MascaraCampo.formatarMoeda(525000))
        assertEquals("R$ 1.234.567,89", MascaraCampo.formatarMoeda(123456789))
    }

    @Test
    fun `digitar acrescenta centavos da direita para a esquerda`() {
        // texto atual "R$ 5.250,00" + digitar "1" → 5.250,001 → 52.500,01
        assertEquals(5250001L, MascaraCampo.centavosDe("R$ 5.250,001"))
        assertEquals(5L, MascaraCampo.centavosDe("5"))
        assertEquals(50L, MascaraCampo.centavosDe("R$ 0,05" + "0"))
    }

    @Test
    fun `apagar remove o ultimo digito`() {
        // "R$ 5.250,00" → apagar → "R$ 5.250,0" → 525,00
        assertEquals(52500L, MascaraCampo.centavosDe("R$ 5.250,0"))
    }

    @Test
    fun `zeros a esquerda e texto sem digitos`() {
        assertEquals(0L, MascaraCampo.centavosDe("R$ 0,00"))
        assertEquals(0L, MascaraCampo.centavosDe(""))
        assertEquals(12L, MascaraCampo.centavosDe("000012"))
    }

    @Test
    fun `moeda limita a doze digitos descartando o excedente`() {
        assertEquals(999999999999L, MascaraCampo.centavosDe("9999999999999"))
    }

    @Test
    fun `percentual usa duas casas e limita a seis digitos`() {
        assertEquals("0,00", MascaraCampo.formatarPercentual(0))
        assertEquals("5,00", MascaraCampo.formatarPercentual(500))
        assertEquals("15,50", MascaraCampo.formatarPercentual(1550))
        assertEquals("1.000,00", MascaraCampo.formatarPercentual(100000))
        assertEquals(1550, MascaraCampo.basisPointsDe("15,50"))
        assertEquals(999999, MascaraCampo.basisPointsDe("99999999"))
        assertEquals(0, MascaraCampo.basisPointsDe(""))
    }

    // ── Decisão de valor digitado (moeda / percentual) ─────────────────

    @Test
    fun `moeda apagar o ultimo digito de valor com um digito vira nulo`() {
        // "R$ 0,05" → apagar → "R$ 0,0" (valor 0 ao apagar = campo vazio)
        assertNull(MascaraCampo.valorMoedaDigitado("R$ 0,05", "R$ 0,0"))
    }

    @Test
    fun `moeda apagar com valor restante mantem o valor`() {
        assertEquals(52500L, MascaraCampo.valorMoedaDigitado("R$ 5.250,00", "R$ 5.250,0"))
    }

    @Test
    fun `moeda digitar em campo vazio`() {
        assertEquals(5L, MascaraCampo.valorMoedaDigitado("", "5"))
    }

    @Test
    fun `moeda texto sem digitos vira nulo`() {
        assertNull(MascaraCampo.valorMoedaDigitado("R$ 0,05", ""))
        assertNull(MascaraCampo.valorMoedaDigitado("R$ 0,05", "R$ "))
    }

    @Test
    fun `moeda excedente de digitos descarta o mais novo`() {
        val cheio = MascaraCampo.formatarMoeda(999_999_999_999L)
        assertEquals(999_999_999_999L, MascaraCampo.valorMoedaDigitado(cheio, cheio + "1"))
    }

    @Test
    fun `moeda texto inalterado devolve o mesmo valor`() {
        val texto = MascaraCampo.formatarMoeda(525037L)
        assertEquals(525037L, MascaraCampo.valorMoedaDigitado(texto, texto))
    }

    @Test
    fun `percentual apagar ate zero vira nulo`() {
        assertNull(MascaraCampo.basisPointsDigitado("0,05", "0,0"))
    }

    @Test
    fun `percentual apagar com valor restante mantem o valor`() {
        assertEquals(155, MascaraCampo.basisPointsDigitado("15,50", "15,5"))
    }

    @Test
    fun `percentual digitar em campo vazio`() {
        assertEquals(1, MascaraCampo.basisPointsDigitado("", "1"))
    }

    @Test
    fun `percentual texto sem digitos vira nulo`() {
        assertNull(MascaraCampo.basisPointsDigitado("0,05", ""))
    }

    @Test
    fun `percentual excedente de digitos descarta o mais novo`() {
        val cheio = MascaraCampo.formatarPercentual(999_999)
        assertEquals(999_999, MascaraCampo.basisPointsDigitado(cheio, cheio + "1"))
    }

    @Test
    fun `percentual texto inalterado devolve o mesmo valor`() {
        val texto = MascaraCampo.formatarPercentual(501)
        assertEquals(501, MascaraCampo.basisPointsDigitado(texto, texto))
    }
}
