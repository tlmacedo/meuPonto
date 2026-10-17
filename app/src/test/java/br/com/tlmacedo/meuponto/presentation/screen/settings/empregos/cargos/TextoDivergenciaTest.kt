package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais.DivergenciaCascata
import org.junit.Assert.assertEquals
import org.junit.Test

class TextoDivergenciaTest {

    @Test
    fun `texto mostra esperado base gravado e diferenca negativa`() {
        val d = DivergenciaCascata(base = 5400.0, percentual = 10.0, esperado = 5940.0, gravado = 5775.0)
        assertEquals(
            "Esperado R$ 5.940,00 (10,00% sobre R$ 5.400,00). Gravado R$ 5.775,00. Diferença −R$ 165,00",
            d.texto()
        )
    }

    @Test
    fun `diferenca positiva usa sinal de mais`() {
        val d = DivergenciaCascata(base = 5000.0, percentual = 5.0, esperado = 5250.0, gravado = 5300.5)
        assertEquals(
            "Esperado R$ 5.250,00 (5,00% sobre R$ 5.000,00). Gravado R$ 5.300,50. Diferença +R$ 50,50",
            d.texto()
        )
    }
}
