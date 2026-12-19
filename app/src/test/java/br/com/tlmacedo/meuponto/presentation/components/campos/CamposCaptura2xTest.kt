package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.Locale

/** Mesma família e calendário com fonte 2.0× a 360dp: nada corta, o campo cresce em altura. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h2800dp-xxhdpi")
class CamposCaptura2xTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String) {
        composeRule.onRoot().captureRoboImage("src/test/snapshots/campos/$nome.png")
    }

    @Test
    fun familia_escuro_fonte2x() {
        RuntimeEnvironment.setFontScale(2f)
        composeRule.setContent { TemaDeCaptura("dark") { FormularioDeExemplo(Locale.forLanguageTag("pt-BR")) } }
        gravar("familia_escuro_fonte2x")
    }

    @Test
    fun familia_claro_fonte2x() {
        RuntimeEnvironment.setFontScale(2f)
        composeRule.setContent { TemaDeCaptura("light") { FormularioDeExemplo(Locale.US) } }
        gravar("familia_claro_fonte2x")
    }

    @Test
    fun calendario_periodo_fonte2x() {
        RuntimeEnvironment.setFontScale(2f)
        composeRule.setContent {
            TemaDeCaptura("dark") {
                CalendarioConteudo(
                    modoPeriodo = true,
                    selecaoInicial = SelecaoPeriodo(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 20)),
                    minimo = null, maximo = null, feriados = emptySet(),
                    cicloDoBanco = null, hoje = LocalDate.of(2026, 3, 19), locale = Locale.forLanguageTag("pt-BR"),
                    onConfirmar = {}, onCancelar = {}, onLimpar = null,
                )
            }
        }
        gravar("calendario_periodo_fonte2x")
    }
}
