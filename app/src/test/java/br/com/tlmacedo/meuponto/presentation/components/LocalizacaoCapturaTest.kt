package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime
import java.time.LocalTime

/** Capturas da folha de localização a 360dp (mockup 3): com e sem endereço, e fonte 2,0×. Dados fictícios. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h760dp-xxhdpi")
class LocalizacaoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun capturar(
        nome: String,
        tema: String,
        endereco: String? = null,
        fonte: Float = 1f,
        latitude: Double? = -3.119028
    ) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                LocalizacaoModal(
                    ponto = Ponto(
                        id = 7,
                        empregoId = 5,
                        dataHora = LocalDateTime.of(2026, 10, 12, 8, 2),
                        horaConsiderada = LocalTime.of(8, 2),
                        latitude = latitude,
                        longitude = -60.021731,
                        endereco = endereco
                    ),
                    tipoPonto = TipoPonto.ENTRADA,
                    onDismiss = {}
                )
            }
        }
        composeRule.onNode(isDialog()).captureRoboImage("src/test/snapshots/localizacao/$nome.png")
    }

    @Test
    fun comEndereco_escuro() = capturar("com_endereco_escuro", "dark", ENDERECO)

    @Test
    fun comEndereco_claro() = capturar("com_endereco_claro", "light", ENDERECO)

    @Test
    fun semEndereco_escuro() = capturar("sem_endereco_escuro", "dark")

    @Test
    fun semEndereco_claro() = capturar("sem_endereco_claro", "light")

    @Test
    fun comEndereco_escuro_fonte2x() = capturar("com_endereco_escuro_fonte2x", "dark", ENDERECO, fonte = 2f)

    @Test
    fun semLocalizacao_escuro() = capturar("sem_localizacao_escuro", "dark", latitude = null)

    private companion object {
        const val ENDERECO = "Avenida Exemplo, Centro"
    }
}
