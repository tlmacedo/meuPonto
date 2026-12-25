package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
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
 * Capturas do Guia de Recursos (cartões neutros, pontos neutros, destaque em acento secundário), em Escuro 1
 * e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/guia_recursos/`. As capturas reais do app não entram: um quadro neutro ocupa o lugar
 * (só no teste), para não travar o Robolectric com o pager de imagens.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class GuiaRecursosCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String, fonte: Float, tema: String, destaque: String?) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    GuiaRecursosConteudo(
                        recursos = GuiaRecursosData.recursos,
                        recursoDestacadoId = destaque,
                        imagemPasso = { passo, mod ->
                            Box(
                                modifier = mod.background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Captura real do app",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/guia_recursos/$nome.png")
    }

    private val idDestaque get() = GuiaRecursosData.recursos.first().id

    @Test fun lista_escuro() = gravar("lista_escuro", 1f, "dark", null)

    @Test fun lista_claro() = gravar("lista_claro", 1f, "light", null)

    @Test fun destaque_escuro() = gravar("destaque_escuro", 1f, "dark", idDestaque)

    @Test fun destaque_claro() = gravar("destaque_claro", 1f, "light", idDestaque)

    @Test fun lista_escuro_fonte2x() = gravar("lista_escuro_fonte2x", 2f, "dark", null)

    @Test fun destaque_claro_fonte2x() = gravar("destaque_claro_fonte2x", 2f, "light", idDestaque)
}
