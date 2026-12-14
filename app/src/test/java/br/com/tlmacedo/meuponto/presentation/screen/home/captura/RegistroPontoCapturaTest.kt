package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.presentation.components.RegistrarTimeHeroCard
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Capturas do cartão de horário do modal de registro (tema escuro, 360dp, fonte normal e 2.0×). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class RegistroPontoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun capturar(nome: String, fonte: Float) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                Surface {
                    RegistrarTimeHeroCard(
                        hora = "17:31",
                        enabled = true,
                        horaAutoFilled = false,
                        ocrSucesso = false,
                        confianca = 0f,
                        accentColor = MaterialTheme.colorScheme.error,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        onClick = {}
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/$nome.png")
    }

    @Test
    fun cartaoHorario() = capturar("registro_cartao_horario", 1f)

    @Test
    fun cartaoHorario_fonteGrande() = capturar("registro_cartao_horario_fonte2", 2f)
}
