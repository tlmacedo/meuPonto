package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeContent
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeUiState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.ProvideAdaptiveInfo
import com.github.takahirom.roborazzi.captureRoboImage
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import java.time.LocalDate
import java.time.LocalTime
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Spike: prova que a Home renderiza e é capturada na JVM com a toolchain do projeto. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HomeCapturaSpikeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun congelarRelogio() {
        // A Home lê LocalTime.now()/LocalDate.now() direto; congela para a captura ser determinística.
        val hora = LocalTime.of(8, 30, 0)
        val data = LocalDate.of(2026, 10, 12)
        mockkStatic(LocalTime::class, LocalDate::class)
        every { LocalTime.now() } returns hora
        every { LocalDate.now() } returns data
    }

    @After
    fun descongelarRelogio() {
        unmockkStatic(LocalTime::class, LocalDate::class)
    }

    @Test
    fun home_vazia_compacta() {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                ProvideAdaptiveInfo {
                    HomeContent(
                        uiState = HomeUiState(),
                        onAction = {},
                        onNavigateToFotoVisualizacao = {},
                        verificarDiaEspecialUseCase = null,
                        ausenciaRepository = null,
                        onNavigateToPendencias = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/home/spike_vazia_compacta.png")
    }
}
