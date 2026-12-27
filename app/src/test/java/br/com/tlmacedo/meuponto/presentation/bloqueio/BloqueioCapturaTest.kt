package br.com.tlmacedo.meuponto.presentation.bloqueio

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Capturas da tela "MeuPonto bloqueado" (C-100). Saída em `src/test/snapshots/bloqueio/`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class BloqueioCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String, tema: String, erro: Boolean, fonte: Float = 1f) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) { BloqueioScreen(erro = erro, onDesbloquear = {}) }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/bloqueio/$nome.png")
    }

    @Test fun escuro() = gravar("escuro", "dark", erro = false)

    @Test fun claro_erro() = gravar("claro_erro", "light", erro = true)

    @Test fun escuro_fonte2x() = gravar("escuro_fonte2x", "dark", erro = true, fonte = 2f)
}
