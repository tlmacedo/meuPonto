package br.com.tlmacedo.meuponto.presentation.screen.calculadora

import androidx.compose.material3.SnackbarHostState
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
 * Capturas da Calculadora de Salário (banco em cartão neutro, campos da família, único botão principal,
 * resultado em cartão neutro), 360dp, Escuro 1 e Claro, fonte 1× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/calculadora_salario/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1000dp-xxhdpi")
class CalculadoraSalarioCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val resultado = ResultadoCalculo(
        valorHoraNormal = 13.64, valorBancoReais = 52.30, valorHorasExtrasReais = 20.45,
        projecaoMesReais = 3052.30, totalBrutoReais = 3052.30, bancoPosivito = true
    )

    private fun estado(banco: Int, comResultado: Boolean, horas: String = "220") = CalculadoraSalarioUiState(
        salarioBrutoTexto = "3000,00", horasContratadasTexto = horas, bancoDeSaldoMinutos = banco,
        nomeEmprego = "Sidia Instituto de Ciência e Tecnologia", carregandoBanco = false,
        resultado = if (comResultado) resultado else null
    )

    private fun gravar(nome: String, fonte: Float, tema: String, ui: CalculadoraSalarioUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                CalculadoraSalarioContent(
                    uiState = ui, snackbarHostState = SnackbarHostState(), logo = null,
                    onNavigateBack = {}, onSalarioChange = {}, onHorasContratadasChange = {}, onCalcular = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/calculadora_salario/$nome.png")
    }

    @Test fun escuro() = gravar("escuro", 1f, "dark", estado(125, comResultado = true))

    @Test fun claro_banco_negativo() = gravar("claro_banco_negativo", 1f, "light", estado(-95, false, "187,5"))

    @Config(qualifiers = "pt-rBR-w360dp-h2000dp-xxhdpi")
    @Test fun escuro_fonte2x() = gravar("escuro_fonte2x", 2f, "dark", estado(125, comResultado = true))

    @Config(qualifiers = "pt-rBR-w360dp-h2000dp-xxhdpi")
    @Test fun claro_fonte2x() = gravar("claro_fonte2x", 2f, "light", estado(125, comResultado = true))
}
