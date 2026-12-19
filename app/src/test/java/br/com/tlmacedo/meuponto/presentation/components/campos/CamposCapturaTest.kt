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

/**
 * Capturas da família de campos padrão (C-87) a 360dp: Escuro 1 em pt-BR e Claro em en-US, fonte 1.0×,
 * mais os dois calendários (data e período, com `Wxx`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h980dp-xxhdpi")
class CamposCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ptBr = Locale.forLanguageTag("pt-BR")
    private val hoje = LocalDate.of(2026, 3, 19)

    private fun gravar(nome: String) {
        composeRule.onRoot().captureRoboImage("src/test/snapshots/campos/$nome.png")
    }

    @Test
    fun familia_escuro() {
        RuntimeEnvironment.setFontScale(1f)
        composeRule.setContent { TemaDeCaptura("dark") { FormularioDeExemplo(ptBr) } }
        gravar("familia_escuro")
    }

    @Test
    fun familia_claro_enUs() {
        RuntimeEnvironment.setFontScale(1f)
        composeRule.setContent { TemaDeCaptura("light") { FormularioDeExemplo(Locale.US) } }
        gravar("familia_claro")
    }

    @Test
    fun calendario_data() {
        RuntimeEnvironment.setFontScale(1f)
        composeRule.setContent {
            TemaDeCaptura("dark") {
                CalendarioConteudo(
                    modoPeriodo = false, selecaoInicial = SelecaoPeriodo(LocalDate.of(2026, 3, 1)),
                    minimo = null, maximo = null, feriados = setOf(LocalDate.of(2026, 3, 3)),
                    cicloDoBanco = null, hoje = hoje, locale = ptBr,
                    onConfirmar = {}, onCancelar = {}, onLimpar = null,
                )
            }
        }
        gravar("calendario_data")
    }

    @Test
    fun calendario_periodo() {
        RuntimeEnvironment.setFontScale(1f)
        composeRule.setContent {
            TemaDeCaptura("dark") {
                CalendarioConteudo(
                    modoPeriodo = true,
                    selecaoInicial = SelecaoPeriodo(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 20)),
                    minimo = null, maximo = null, feriados = setOf(LocalDate.of(2026, 3, 3)),
                    cicloDoBanco = LocalDate.of(2026, 2, 26)..LocalDate.of(2026, 3, 25), hoje = hoje, locale = ptBr,
                    onConfirmar = {}, onCancelar = {}, onLimpar = null,
                )
            }
        }
        gravar("calendario_periodo")
    }

    @Test
    fun calendario_periodo_claro_enUs() {
        RuntimeEnvironment.setFontScale(1f)
        composeRule.setContent {
            TemaDeCaptura("light") {
                CalendarioConteudo(
                    modoPeriodo = true,
                    selecaoInicial = SelecaoPeriodo(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 20)),
                    minimo = null, maximo = null, feriados = emptySet(),
                    cicloDoBanco = null, hoje = hoje, locale = Locale.US,
                    onConfirmar = {}, onCancelar = {}, onLimpar = null,
                )
            }
        }
        gravar("calendario_periodo_claro_enus")
    }
}
