package br.com.tlmacedo.meuponto.util.helper

import org.junit.Assert.assertEquals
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
}
