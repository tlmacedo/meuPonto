package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.height
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * C-155: com fonte grande os últimos campos de "Novo evento de saldo" saíam espremidos e não havia como rolar até eles.
 * Janela de 800dp de largura pelo motivo descrito em `ExcluirPontoDialogTest`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // mede o texto de verdade: a rolagem com fonte grande depende disso
@Config(sdk = [35], qualifiers = "pt-rBR-w800dp-h610dp-xhdpi")
class NovoEventoSaldoDialogTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `em janela baixa com fonte grande a justificativa e alcancada rolando e os botoes ficam a vista`() {
        RuntimeEnvironment.setFontScale(2f)
        compose.setContent {
            MeuPontoTheme(temaForcado = "light") {
                NovoEventoSaldoDialog(onDismiss = {}, onConfirm = { _, _, _, _ -> })
            }
        }

        val justificativa = compose.onNode(hasSetTextAction())
        justificativa.performScrollTo().assertIsDisplayed()
        justificativa.performTextInput("Saldo do sistema antigo")

        // Uma linha de texto com fonte 2,0×: menos que isto é o campo espremido de antes.
        val altura = justificativa.getUnclippedBoundsInRoot().height.value
        assertTrue("justificativa espremida: ${altura}dp", altura >= 24f)
        compose.onNodeWithText("Saldo do sistema antigo").assertIsDisplayed()
        compose.onNodeWithText("Novo evento de saldo").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        // Sem duração informada, criar continua desligado.
        compose.onNodeWithText("Criar evento").assertIsDisplayed().assertIsNotEnabled()
    }
}
