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
                    val razao = razaoContraste(corTextoDaCategoria(cat), fundoTingidoDaCategoria(cat))
                    // Fundo da categoria vs célula neutra (surfaceContainerHigh): quão distinto é.
                    val distincao = razaoContraste(fundoTingidoDaCategoria(cat), MaterialTheme.colorScheme.surfaceContainerHigh)
                    println("CONTRASTE $tema/$cat texto=${"%.2f".format(razao)} fundoVsNeutra=${"%.2f".format(distincao)}")
                    assertTrue("$tema/$cat contraste $razao", razao >= CONTRASTE_ALVO_ROTULO)
                    // Piso baixo de propósito: o fundo é bem suave; a distinção vem da borda de 2dp na cor cheia.
                    assertTrue("$tema/$cat fundo pouco distinto $distincao", distincao >= 1.15f)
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
