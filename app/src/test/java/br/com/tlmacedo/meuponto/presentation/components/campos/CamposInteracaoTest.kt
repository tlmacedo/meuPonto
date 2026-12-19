package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class CamposInteracaoTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tocarNoRotuloDoCampoDataAbreOCalendario() {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoData(
                    data = LocalDate.of(2026, 3, 1), onDataChange = {}, rotulo = "Início do cargo",
                    locale = Locale.forLanguageTag("pt-BR"),
                )
            }
        }
        // O rótulo é parte da área clicável (nó mesclado com o valor).
        composeRule.onNodeWithText("Início do cargo", substring = true).performClick()
        composeRule.onNodeWithText("Confirmar").assertIsDisplayed()
        composeRule.onNodeWithText("Março de 2026").assertIsDisplayed()
    }

    @Test
    fun confirmarNoCalendarioDevolveADataEscolhida() {
        var escolhida: LocalDate? = null
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoData(
                    data = LocalDate.of(2026, 3, 1), onDataChange = { escolhida = it }, rotulo = "Data",
                    locale = Locale.forLanguageTag("pt-BR"),
                )
            }
        }
        composeRule.onNodeWithText("Data", substring = true).performClick()
        composeRule.onNodeWithText("Hoje").performClick()
        composeRule.onNodeWithText("Confirmar").performClick()
        assertEquals(LocalDate.now(), escolhida)
    }

    @Test
    fun campoNumeroIgnoraLetras() {
        var valor by mutableStateOf("")
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoNumero(valor = valor, onValorChange = { valor = it }, rotulo = "NSR")
            }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("a1b2c3")
        composeRule.waitForIdle()
        assertEquals("123", valor)
    }
}
