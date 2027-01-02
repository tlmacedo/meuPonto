package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performScrollTo
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Capturas da janela inteira "Novo evento de saldo" (C-155). Os campos sozinhos, a 360dp, estão em
 * `CamposLote1CapturaTest`.
 *
 * Em 800dp de largura porque, no Robolectric, janela com campo de texto não fica ociosa se o menor lado tem menos de
 * 600dp (ver `ExcluirPontoDialogTest`). A de fonte 2,0× é baixa para mostrar o corpo rolando com os botões à vista.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w800dp-h900dp-xhdpi")
class NovoEventoSaldoDialogCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String, tema: String, fonte: Float = 1f, noFim: Boolean = false) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                NovoEventoSaldoDialog(onDismiss = {}, onConfirm = { _, _, _, _ -> }, hoje = LocalDate.of(2026, 12, 1))
            }
        }
        // A justificativa é o último campo.
        if (noFim) composeRule.onNode(hasSetTextAction()).performScrollTo()
        composeRule.onNode(isDialog()).captureRoboImage("src/test/snapshots/novo-evento-saldo/$nome.png")
    }

    @Test
    fun janela_escuro() = gravar("janela_escuro", "dark")

    @Test
    fun janela_claro() = gravar("janela_claro", "light")

    @Test
    @Config(qualifiers = "pt-rBR-w800dp-h610dp-xhdpi")
    fun janela_baixa_escuro_fonte2x() = gravar("janela_baixa_escuro_fonte2x", "dark", 2f)

    @Test
    @Config(qualifiers = "pt-rBR-w800dp-h610dp-xhdpi")
    fun janela_baixa_rolada_escuro_fonte2x() = gravar("janela_baixa_rolada_escuro_fonte2x", "dark", 2f, noFim = true)
}
