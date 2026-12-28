package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Posição do valor em texto do [ItemDeGrupo] (C-108): abaixo do texto quando há ícone ou a fonte é grande, à
 * direita só sem ícone e com fonte normal. O leitor de tela continua ouvindo tudo na mesma linha.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ItemDeGrupoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun montar(fonte: Float, icone: ImageVector?) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            // O MeuPontoTheme fornece o LocalAdaptiveInfo com a escala de fonte do aparelho.
            MeuPontoTheme(temaForcado = "dark") {
                ItemDeGrupo(titulo = TITULO, descricao = DESCRICAO, icone = icone, valor = VALOR, onClick = {})
            }
        }
    }

    private fun limites(texto: String): Rect =
        composeRule.onNodeWithText(texto, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun assertValorAbaixo() {
        val descricao = limites(DESCRICAO)
        val valor = limites(VALOR)
        assertTrue("valor deveria estar abaixo da descrição: $valor x $descricao", valor.top >= descricao.bottom)
        assertEquals("valor alinhado ao título", limites(TITULO).left, valor.left, 1f)
    }

    @Test
    fun com_icone_o_valor_fica_abaixo_do_texto() {
        montar(fonte = 1f, icone = IconesApp.Alarme)
        assertValorAbaixo()
    }

    @Test
    fun sem_icone_e_fonte_normal_o_valor_fica_a_direita() {
        montar(fonte = 1f, icone = null)
        val titulo = limites(TITULO)
        val descricao = limites(DESCRICAO)
        val valor = limites(VALOR)
        assertTrue("valor deveria estar à direita: $valor x $descricao", valor.left >= descricao.right)
        assertTrue("valor deveria estar na altura do texto: $valor", valor.top < descricao.bottom && valor.bottom > titulo.top)
    }

    @Test
    fun fonte_grande_o_valor_fica_abaixo_mesmo_sem_icone() {
        montar(fonte = 1.3f, icone = null)
        assertValorAbaixo()
    }

    /** A combinação que as telas usam a partir de 1,3×: a linha tem ícone, mas ele some com a fonte grande. */
    @Test
    fun com_icone_e_fonte_grande_o_valor_continua_abaixo() {
        montar(fonte = 2f, icone = IconesApp.Alarme)
        assertValorAbaixo()
    }

    @Test
    fun leitor_de_tela_ouve_titulo_descricao_e_valor_na_mesma_linha() {
        montar(fonte = 1f, icone = IconesApp.Alarme)
        composeRule.onNodeWithText(TITULO)
            .assertHasClickAction()
            .assertTextContains(DESCRICAO)
            .assertTextContains(VALOR)
    }

    private companion object {
        const val TITULO = "Alertas exatos"
        const val DESCRICAO = "Permissão ativa"
        const val VALOR = "Autorizado"
    }
}
