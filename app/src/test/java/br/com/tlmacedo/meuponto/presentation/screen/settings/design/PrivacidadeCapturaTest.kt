package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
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

/**
 * Capturas da Privacidade redesenhada (cartão neutro com 3 seções recolhíveis, LinhaSwitch, CampoTexto no diálogo):
 * Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×, mais o diálogo de exclusão. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/privacidade/`. Sem Hilt: usa o corpo sem estado.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class PrivacidadeCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravarTela(nome: String, fonte: Float, tema: String, estado: PrivacidadeUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PrivacidadeCorpo(
                        uiState = estado, alvoBusca = null, alvoDestacado = null,
                        onBiometria = {}, onBloqueioAutomatico = {}, onOcultarPreview = {},
                        onExportar = {}, onExcluir = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/privacidade/$nome.png")
    }

    private val comBiometria = PrivacidadeUiState(biometriaHabilitada = true, bloqueioAutomatico = true, ocultarPreview = true)

    @Test fun escuro() = gravarTela("escuro", 1f, "dark", comBiometria)

    @Test fun claro_sem_biometria() = gravarTela("claro_sem_biometria", 1f, "light", PrivacidadeUiState(ocultarPreview = true))

    @Test fun escuro_fonte2x() = gravarTela("escuro_fonte2x", 2f, "dark", comBiometria)

    @Test fun claro_fonte2x() = gravarTela("claro_fonte2x", 2f, "light", comBiometria)


}
