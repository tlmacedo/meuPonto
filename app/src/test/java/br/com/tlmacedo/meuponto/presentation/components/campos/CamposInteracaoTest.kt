package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotEnabled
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

    @Test
    fun botaoLimparDoCampoTextoTemNoProprioDeAcessibilidade() {
        // O nó mesclado do campo não pode engolir o "Limpar": o TalkBack precisa focar e acionar o botão sozinho.
        var valor by mutableStateOf("Analista")
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoTexto(valor = valor, onValorChange = { valor = it }, rotulo = "Cargo")
            }
        }
        composeRule.onNodeWithContentDescription("Limpar").assertHasClickAction().performClick()
        composeRule.waitForIdle()
        assertEquals("", valor)
    }

    @Test
    fun atalhoForaDoLimiteFicaDesabilitado() {
        // Com máximo = ontem, "Hoje" não pode ser escolhido pelo atalho (a grade já desabilita o dia).
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoData(
                    data = LocalDate.now().minusDays(1), onDataChange = {}, rotulo = "Data",
                    maximo = LocalDate.now().minusDays(1), locale = Locale.forLanguageTag("pt-BR"),
                )
            }
        }
        composeRule.onNodeWithText("Data", substring = true).performClick()
        composeRule.onNodeWithText("Hoje").assertIsNotEnabled()
    }

    @Test
    fun confirmarDesabilitadoQuandoADataAtualEstaForaDoLimite() {
        // Data já salva antes do mínimo: o calendário abre nela, mas não deixa confirmar sem escolher outra.
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoData(
                    data = LocalDate.of(2026, 3, 1), onDataChange = {}, rotulo = "Término",
                    minimo = LocalDate.of(2026, 3, 10), locale = Locale.forLanguageTag("pt-BR"),
                )
            }
        }
        composeRule.onNodeWithText("Término", substring = true).performClick()
        composeRule.onNodeWithText("Confirmar").assertIsNotEnabled()
    }
}
