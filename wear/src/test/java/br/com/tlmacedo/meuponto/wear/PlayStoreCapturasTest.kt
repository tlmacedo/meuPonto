package br.com.tlmacedo.meuponto.wear

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Gera as capturas quadradas (1:1) do relógio para a ficha do Play Console, a partir da tela real
 * ([WearApp]) com valores de exemplo. Saída: arquivos PNG em `wear/build/play-store-capturas`.
 *
 * Não compara nada: serve só para (re)gerar as imagens quando a tela do relógio mudar.
 * Como rodar: `./gradlew :wear:testDebugUnitTest --tests '*PlayStoreCapturasTest*'`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w320dp-h320dp-round-xxhdpi")
class PlayStoreCapturasTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun capturar(nome: String, conteudo: @androidx.compose.runtime.Composable () -> Unit) {
        // O TimeText tem animação contínua: o Compose nunca fica "ocioso". Controla o relógio na mão.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            // Quadrado preto com a tela redonda do relógio dentro.
            Box(Modifier.size(227.dp).testTag("tela").background(Color.Black)) {
                Box(Modifier.size(227.dp).clip(CircleShape).background(Color.Black)) {
                    conteudo()
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(1_000)
        val pasta = File("build/play-store-capturas").apply { mkdirs() }
        composeRule.onNodeWithTag("tela").captureRoboImage(File(pasta, "$nome.png").path)
    }

    @Test
    fun trabalhando() = capturar("wear-1-trabalhando") {
        WearApp(
            dia = "15/11",
            trabalhado = "05h 12min",
            saldoDia = "-02h 48min",
            banco = "+09h 24min",
            emExpediente = true,
            ultimoPonto = "08:00",
            ultimoTipo = "Entrada",
            onRegisterPoint = {}
        )
    }

    @Test
    fun foraDoExpediente() = capturar("wear-2-fora") {
        WearApp(
            dia = "14/11",
            trabalhado = "08h 00min",
            saldoDia = "+00h 00min",
            banco = "+09h 24min",
            emExpediente = false,
            ultimoPonto = "17:30",
            ultimoTipo = "Saída",
            onRegisterPoint = {}
        )
    }

    @Test
    fun saldoNegativo() = capturar("wear-3-saldo-negativo") {
        WearApp(
            dia = "13/11",
            trabalhado = "07h 15min",
            saldoDia = "-00h 45min",
            banco = "-01h 30min",
            emExpediente = false,
            ultimoPonto = "16:45",
            ultimoTipo = "Saída",
            onRegisterPoint = {}
        )
    }
}
