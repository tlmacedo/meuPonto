package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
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
                    val fundo = fundoTingidoDaCategoria(cat)
                    val neutra = MaterialTheme.colorScheme.surfaceContainerHigh
                    val razao = razaoContraste(corTextoDaCategoria(cat), fundo)
                    println("CONTRASTE $tema/$cat texto=${"%.2f".format(razao)} luminanciaFundo=${"%.2f".format(luminanciaWcag(fundo))} neutra=${"%.2f".format(luminanciaWcag(neutra))}")
                    assertTrue("$tema/$cat contraste $razao", razao >= CONTRASTE_ALVO_ROTULO)
                    // No escuro o pastel é bem mais claro que a célula neutra vizinha (no claro as duas são claras).
                    if (tema == "dark") assertTrue("$tema/$cat pastel nao e mais claro que a neutra", luminanciaWcag(fundo) > luminanciaWcag(neutra))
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
