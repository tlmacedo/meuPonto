package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Contraste WCAG do texto de categoria sobre o fundo tingido, com os tokens reais dos dois temas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarDiaContrasteTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun medir(tema: String) {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                CategoriaDia.entries.forEach { cat ->
                    // Mesmo composite do CalendarDay: cor da categoria translúcida sobre surfaceContainerHigh.
                    val fundo = fundoTingidoDaCategoria(cat)
                    val neutra = MaterialTheme.colorScheme.surfaceContainerHigh
                    val razao = razaoContraste(corTextoDaCategoria(cat), fundo)
                    val distincao = razaoContraste(fundo, neutra)
                    println("CONTRASTE $tema/$cat texto=${"%.2f".format(razao)} fundoVsNeutra=${"%.2f".format(distincao)}")
                    assertTrue("$tema/$cat contraste $razao", razao >= CONTRASTE_ALVO_ROTULO)
                    // Fundo com a cor da categoria (não branco): distinguível da célula neutra vizinha.
                    assertTrue("$tema/$cat fundo pouco distinto $distincao", distincao >= 1.15f)
                    // Texto pequeno de apoio (4,5:1): saldo positivo/negativo, banco indisponível, número do dia e "hoje".
                    val apoio = mapOf(
                        "saldo+" to corSobreFundoDaCategoria(saldoColor(60), cat, true),
                        "saldo-" to corSobreFundoDaCategoria(saldoColor(-60), cat, true),
                        "bancoIndisp" to corSobreFundoDaCategoria(MaterialTheme.colorScheme.onSurfaceVariant, cat, true),
                        "numero" to corNumeroDoDiaNaCategoria(cat, hoje = false),
                        "hoje" to corNumeroDoDiaNaCategoria(cat, hoje = true)
                    )
                    apoio.forEach { (nome, cor) ->
                        val r = razaoContraste(cor, fundo)
                        println("APOIO $tema/$cat/$nome=${"%.2f".format(r)}")
                        assertTrue("$tema/$cat/$nome contraste $r", r >= CONTRASTE_MINIMO_TEXTO)
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `texto de categoria tem contraste minimo no tema claro`() = medir("light")

    @Test
    fun `texto de categoria tem contraste minimo no tema escuro`() = medir("dark")

    @Test
    fun `preto sobre branco tem 21 de contraste`() {
        assertEquals(21f, razaoContraste(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.White), 0.01f)
    }
}
