package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.comparar

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Capturas da Comparar Versões redesenhada: seções abertas/fechadas e erro, Escuro 1 e Claro,
 * 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/comparar_versoes/`. Sem Hilt: usa o corpo sem scaffold.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class CompararVersoesCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val v1 = VersaoJornada(
        empregoId = 1, numeroVersao = 3, descricao = "Jornada padrão", vigente = false,
        dataInicio = LocalDate.of(2025, 3, 1), dataFim = LocalDate.of(2026, 2, 28),
        cargaHorariaDiariaMinutos = 480
    )
    private val v2 = VersaoJornada(
        empregoId = 1, numeroVersao = 4, descricao = "Jornada reduzida", vigente = true,
        dataInicio = LocalDate.of(2026, 3, 1), cargaHorariaDiariaMinutos = 360
    )
    private val ok = CompararVersoesUiState(isLoading = false, versao1 = v1, versao2 = v2)

    private fun gravar(
        nome: String, fonte: Float, tema: String, estado: CompararVersoesUiState,
        abertas: Set<Int> = setOf(0, 1)
    ) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CompararVersoesCorpo(uiState = estado, secoesAbertasInicial = abertas)
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/comparar_versoes/$nome.png")
    }

    @Test fun escuro_abertas() = gravar("escuro_abertas", 1f, "dark", ok)

    @Test fun claro_abertas() = gravar("claro_abertas", 1f, "light", ok)

    @Test fun escuro_fechada() = gravar("escuro_fechada", 1f, "dark", ok, setOf(0))

    @Test fun claro_fechada() = gravar("claro_fechada", 1f, "light", ok, emptySet())

    @Test fun escuro_erro() =
        gravar("escuro_erro", 1f, "dark", CompararVersoesUiState(isLoading = false, errorMessage = "Uma ou ambas as versões não foram encontradas"))

    @Test fun claro_erro() =
        gravar("claro_erro", 1f, "light", CompararVersoesUiState(isLoading = false, errorMessage = "Uma ou ambas as versões não foram encontradas"))

    @Test fun escuro_abertas_fonte2x() = gravar("escuro_abertas_fonte2x", 2f, "dark", ok)

    @Test fun claro_abertas_fonte2x() = gravar("claro_abertas_fonte2x", 2f, "light", ok)
}
