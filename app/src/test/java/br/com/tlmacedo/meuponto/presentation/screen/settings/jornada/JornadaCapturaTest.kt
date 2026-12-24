package br.com.tlmacedo.meuponto.presentation.screen.settings.jornada

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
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
 * Capturas da Jornada redesenhada (um cartão neutro com 3 CampoDuracao e dica em linha neutra): Escuro 1 e Claro,
 * 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/jornada/`.
 * O cenário reproduz o conteúdo da tela, sem Hilt.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class JornadaCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String, fonte: Float, tema: String) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    JornadaConteudo(
                        uiState = JornadaUiState(
                            cargaHorariaMinutos = 480, intervaloMinimoMinutos = 60, toleranciaGeralMinutos = 10,
                        ),
                        highlightedTarget = null,
                        listState = rememberLazyListState(),
                        onAction = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/jornada/$nome.png")
    }

    @Test fun jornada() = gravar("jornada", 1f, "dark")

    @Test fun jornada_claro() = gravar("jornada_claro", 1f, "light")

    @Test fun jornada_fonte2x() = gravar("jornada_fonte2x", 2f, "dark")

    @Test fun jornada_claro_fonte2x() = gravar("jornada_claro_fonte2x", 2f, "light")
}
