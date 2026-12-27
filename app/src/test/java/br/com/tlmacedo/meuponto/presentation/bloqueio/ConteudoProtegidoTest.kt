package br.com.tlmacedo.meuponto.presentation.bloqueio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Bloqueado, o conteúdo continua composto, mas some do leitor de tela (C-100). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ConteudoProtegidoTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bloqueadoContinuaCompostoESemSemantica() {
        var aberto by mutableStateOf(false)
        var composicoes = 0
        composeRule.setContent {
            ConteudoProtegido(aberto = aberto) {
                LaunchedEffect(Unit) { composicoes++ }
                Text("saldo do banco de horas")
            }
        }
        composeRule.onNodeWithText("saldo do banco de horas").assertDoesNotExist()
        assertThat(composicoes).isEqualTo(1)

        aberto = true

        composeRule.onNodeWithText("saldo do banco de horas").assertExists()
        // Não foi recriado ao abrir.
        assertThat(composicoes).isEqualTo(1)
    }

    @Test
    fun bloqueadoNaoRecebeToque() {
        var aberto by mutableStateOf(false)
        var toques = 0
        composeRule.setContent {
            ConteudoProtegido(aberto = aberto) {
                Box(Modifier.fillMaxSize().clickable { toques++ })
            }
        }

        composeRule.onRoot().performTouchInput { click() }
        composeRule.waitForIdle()
        assertThat(toques).isEqualTo(0)

        aberto = true
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput { click() }
        composeRule.waitForIdle()
        assertThat(toques).isEqualTo(1)
    }
}
