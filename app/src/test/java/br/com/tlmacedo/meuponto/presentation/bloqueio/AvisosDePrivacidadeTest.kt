package br.com.tlmacedo.meuponto.presentation.bloqueio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Os dois avisos do bloqueio: um de cada vez, e o das chaves antigas por último (C-100). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp")
class AvisosDePrivacidadeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var bloqueioDesligado by mutableStateOf(true)
    private var chavesAntigas by mutableStateOf(true)
    private var outroDialogo by mutableStateOf(false)
    private var abriuPrivacidade = false

    private val tituloAntigas = "Bloqueio do app agora funciona"
    private val textoDesligado =
        "O bloqueio do app foi desligado porque o aparelho está sem bloqueio de tela."

    private fun mostrar() = composeRule.setContent {
        MeuPontoTheme(temaForcado = "dark") {
            AvisosDePrivacidade(
                bloqueioDesligado = bloqueioDesligado,
                chavesAntigas = chavesAntigas,
                outroDialogoAberto = outroDialogo,
                onEntendi = { bloqueioDesligado = false },
                onAbrirPrivacidade = { abriuPrivacidade = true; chavesAntigas = false },
                onAgoraNao = { chavesAntigas = false },
            )
        }
    }

    @Test
    fun chavesAntigasEsperamOAvisoDeBloqueioDesligado() {
        mostrar()
        composeRule.onNodeWithText(textoDesligado).assertExists()
        composeRule.onNodeWithText(tituloAntigas).assertDoesNotExist()

        composeRule.onNodeWithText("Entendi").performClick()

        composeRule.onNodeWithText(tituloAntigas).assertExists()
        composeRule.onNodeWithText("Abrir Privacidade").performClick()
        composeRule.onNodeWithText(tituloAntigas).assertDoesNotExist()
        assertThat(abriuPrivacidade).isTrue()
    }

    @Test
    fun chavesAntigasEsperamOsDemaisDialogos() {
        bloqueioDesligado = false
        outroDialogo = true
        mostrar()
        composeRule.onNodeWithText(tituloAntigas).assertDoesNotExist()

        outroDialogo = false

        composeRule.onNodeWithText(tituloAntigas).assertExists()
        composeRule.onNodeWithText("Agora não").performClick()
        composeRule.onNodeWithText(tituloAntigas).assertDoesNotExist()
        assertThat(abriuPrivacidade).isFalse()
    }
}
