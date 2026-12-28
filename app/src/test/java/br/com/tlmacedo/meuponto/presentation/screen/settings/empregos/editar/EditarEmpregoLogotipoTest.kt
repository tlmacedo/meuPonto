package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Linha "Logotipo da empresa" da edição do emprego (C-113). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h2400dp-xxhdpi")
class EditarEmpregoLogotipoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val acoes = mutableListOf<EditarEmpregoAction>()

    private fun montar(logo: String?, logoSalvo: String? = logo, fonte: Float = 1f) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                EditarEmpregoContent(
                    uiState = EditarEmpregoUiState(
                        isLoading = false, isNovoEmprego = false, logo = logo, originalLogo = logoSalvo,
                    ),
                    onAction = { acoes += it },
                )
            }
        }
    }

    private fun assertAcao(texto: String) {
        composeRule.onNodeWithText(texto).assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
    }

    /** O texto da ação cabe inteiro, sem corte nem quebra no meio da palavra. */
    private fun assertTextoInteiro(texto: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(texto).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val layout = layouts.single()
        assertEquals("$texto em uma linha", 1, layout.lineCount)
        // hasVisualOverflow não serve aqui: em texto de largura livre ele compara com a largura máxima oferecida.
        assertFalse("$texto sem corte na altura", layout.didOverflowHeight)
        assertTrue("$texto sem corte na largura", layout.getLineRight(0) <= layout.size.width)
    }

    @Test
    fun sem_logotipo_mostra_escolher_e_nao_mostra_remover() {
        montar(logo = null)
        assertAcao("Escolher")
        composeRule.onNodeWithText("Remover").assertDoesNotExist()
        composeRule.onNodeWithText("Trocar").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Logo da empresa").assertHasClickAction()
    }

    @Test
    fun com_logotipo_mostra_trocar_e_remover() {
        montar(logo = LOGO)
        assertAcao("Trocar")
        assertAcao("Remover")
        composeRule.onNodeWithText("Escolher").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Logo da empresa").assertHasClickAction()
    }

    @Test
    fun tocar_em_remover_limpa_o_logotipo() {
        montar(logo = LOGO)
        composeRule.onNodeWithText("Remover").performClick()
        assertEquals(listOf<EditarEmpregoAction>(EditarEmpregoAction.AlterarLogo(null)), acoes)
    }

    @Test
    fun alteracao_pendente_mostra_o_valor_anterior_acima_das_acoes() {
        montar(logo = LOGO, logoSalvo = null)
        val antes = composeRule.onNodeWithText("antes sem logotipo").assertIsDisplayed().fetchSemanticsNode()
        val descricao = composeRule.onNodeWithText("Aparece no topo das telas").fetchSemanticsNode()
        val trocar = composeRule.onNodeWithText("Trocar").fetchSemanticsNode()
        assertTrue(antes.boundsInRoot.top >= descricao.boundsInRoot.bottom)
        assertTrue(antes.boundsInRoot.bottom <= trocar.boundsInRoot.top)
    }

    @Test
    fun com_fonte_dobrada_a_miniatura_fica_e_as_acoes_nao_cortam() {
        montar(logo = LOGO, fonte = 2f)
        composeRule.onNodeWithContentDescription("Logo da empresa").assertIsDisplayed()
        assertAcao("Trocar")
        assertAcao("Remover")
        assertTextoInteiro("Trocar")
        assertTextoInteiro("Remover")
    }

    private companion object {
        const val LOGO = "logo-inexistente.png"
    }
}
