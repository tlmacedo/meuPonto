package br.com.tlmacedo.meuponto.presentation.components.relogio

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.tlmacedo.meuponto.presentation.screen.home.AjusteHora
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Cartão de horário do registro: ações dos botões, acessibilidade dos dígitos e marca de OCR. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class CartaoHorarioPontoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ajustes = mutableListOf<AjusteHora>()
    private var digitacoes = 0

    private fun cartao(enabled: Boolean = true, doComprovante: Boolean = false) = composeRule.setContent {
        MeuPontoTheme(temaForcado = "dark") {
            CartaoHorarioPonto(
                hora = "17:31",
                enabled = enabled,
                horaAutoFilled = doComprovante,
                ocrSucesso = doComprovante,
                confianca = 0.92f,
                onDigitar = { digitacoes++ },
                onAjustar = { ajustes += it }
            )
        }
    }

    private val digitos get() = composeRule.onNodeWithContentDescription("17 e 31, toque para digitar")

    @Test
    fun `digitos sao um botao que abre a digitacao`() {
        cartao()
        digitos.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).performClick()
        assertEquals(1, digitacoes)
    }

    @Test
    fun `botoes mandam o ajuste correspondente`() {
        cartao()
        composeRule.onNodeWithContentDescription("Diminuir 1 minuto").performClick()
        composeRule.onNodeWithContentDescription("Aumentar 1 minuto").performClick()
        composeRule.onNodeWithText("−5 min").performClick()
        composeRule.onNodeWithText("Agora").performClick()
        composeRule.onNodeWithText("+5 min").performClick()
        assertEquals(
            listOf(
                AjusteHora.Minutos(-1), AjusteHora.Minutos(1), AjusteHora.Minutos(-5),
                AjusteHora.Agora, AjusteHora.Minutos(5)
            ),
            ajustes
        )
    }

    @Test
    fun `salvando nada responde`() {
        cartao(enabled = false)
        digitos.performClick()
        composeRule.onNodeWithText("Agora").performClick()
        assertEquals(0, digitacoes)
        assertEquals(emptyList<AjusteHora>(), ajustes)
    }

    @Test
    fun `marca do comprovante so aparece em hora lida`() {
        cartao(doComprovante = true)
        composeRule.onNodeWithText("Lido do comprovante").assertExists()
        composeRule.onNodeWithText("92%").assertExists()
    }

    @Test
    fun `hora digitada nao tem marca do comprovante`() {
        cartao()
        composeRule.onNodeWithText("Lido do comprovante").assertDoesNotExist()
    }
}
