package br.com.tlmacedo.meuponto.presentation.components.theme

import android.view.WindowManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * C-155: na janela padrão o corpo rola e os botões ficam à vista; com o teclado, a janela pede para encolher.
 * O efeito do teclado de verdade se confere no aparelho, porque o Robolectric não tem teclado.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // mede o texto de verdade: a rolagem com fonte grande depende disso
@Config(sdk = [35], qualifiers = "w800dp-h610dp-xhdpi")
class ThemedAlertDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private fun abrir(corpoRola: Boolean = true, corpo: (@Composable () -> Unit)?) {
        RuntimeEnvironment.setFontScale(2f)
        compose.setContent {
            MeuPontoTheme(temaForcado = "light") {
                ThemedAlertDialog(
                    onDismissRequest = {},
                    title = { Text("Título") },
                    text = corpo,
                    confirmButton = { Text("Confirmar") },
                    dismissButton = { Text("Cancelar") },
                    corpoRola = corpoRola
                )
            }
        }
    }

    private fun conferirTituloEBotoes() =
        listOf("Título", "Confirmar", "Cancelar").forEach { compose.onNodeWithText(it).assertIsDisplayed() }

    @Test
    fun `corpo mais alto que a janela rola ate o fim, com titulo e botoes a vista`() {
        abrir { Column { repeat(40) { Text("Linha $it") } } }
        conferirTituloEBotoes()
        compose.onNodeWithText("Linha 39").assertIsNotDisplayed()

        compose.onNodeWithText("Linha 39").performScrollTo().assertIsDisplayed()

        conferirTituloEBotoes()
    }

    @Test
    fun `com corpoRola falso a lista do corpo rola sozinha e a janela abre`() {
        // Com o padrão (true) esta mesma lista derruba o app: rolagem dentro de rolagem, sem teto de altura.
        abrir(corpoRola = false) { LazyColumn { items(40) { Text("Linha $it") } } }

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)

        compose.onNodeWithText("Linha 39").assertIsDisplayed()
        conferirTituloEBotoes()
    }

    @Suppress("DEPRECATION") // ADJUST_RESIZE: ver JanelaEncolheComTeclado
    @Test
    fun `a janela pede para encolher com o teclado`() {
        abrir { Text("Corpo") }
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, ajusteDoTeclado())
    }

    @Suppress("DEPRECATION") // ADJUST_RESIZE: ver JanelaEncolheComTeclado
    @Test
    fun `sem corpo a janela tambem pede para encolher`() {
        abrir(corpo = null)
        conferirTituloEBotoes()
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, ajusteDoTeclado())
    }

    private fun ajusteDoTeclado(): Int = compose.runOnIdle {
        val janela = checkNotNull(ShadowDialog.getLatestDialog().window)
        janela.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST
    }
}
