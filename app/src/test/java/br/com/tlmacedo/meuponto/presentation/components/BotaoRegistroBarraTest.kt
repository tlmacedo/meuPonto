package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class BotaoRegistroBarraTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var toques = 0

    private fun mostrar(valor: String, entrada: Boolean = true, habilitado: Boolean = true) =
        composeRule.setContent {
            MeuPontoTheme {
                BotaoRegistroBarra(
                    proximo = ProximoPonto(
                        isEntrada = entrada,
                        descricao = if (entrada) "Entrada" else "Saída",
                        indice = 0
                    ),
                    valor = { valor },
                    onClick = { toques++ },
                    habilitado = habilitado
                )
            }
        }

    @Test
    fun `mostra o rotulo e o relogio com alvo de toque de 56dp`() {
        mostrar("11:26:11", entrada = false)
        composeRule.onNodeWithText("Registrar saída").assertHasClickAction()
            .assertHeightIsAtLeast(56.dp).performClick()
        composeRule.onNodeWithText("11:26:11", useUnmergedTree = true).assertExists()
        assertThat(toques).isEqualTo(1)
    }

    @Test
    fun `desabilitado diz indisponivel e nao responde`() {
        mostrar("Indisponível", habilitado = false)
        composeRule.onNodeWithText("Registrar entrada").assertIsNotEnabled()
        composeRule.onNodeWithText("Indisponível", useUnmergedTree = true).assertExists()
    }
}
