package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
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

/** Tela-piloto da família de campos (C-87): Cargo novo/editar com os campos padrão. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1900dp-xxhdpi")
class EditarCargoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val estado = EditarCargoUiState(
        isLoading = false,
        isNovoCargo = false,
        nomeEmprego = "Empresa Exemplo",
        funcao = "Desenvolvedor Android",
        salarioInicialCentavos = 500000L,
        dataInicio = LocalDate.of(2023, 1, 1),
        isCargoAtual = false,
        dataFim = LocalDate.of(2025, 6, 30),
        ajustes = listOf(
            AjusteFormItem(
                id = 1, tipo = TipoAjusteSalarial.AUMENTO, dataAjuste = LocalDate.of(2023, 7, 1),
                valorCentavos = 550000L, percentual = 10.0, baseVigente = 5000.0,
            ),
        ),
        formularioValido = true,
    )

    private fun gravar(tema: String, fonte: Float, nome: String) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                EditarCargoContent(uiState = estado, onAction = {}, snackbarHostState = remember { SnackbarHostState() })
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/campos/$nome.png")
    }

    @Test fun cargo_escuro() = gravar("dark", 1f, "cargo_escuro")

    @Test fun cargo_claro() = gravar("light", 1f, "cargo_claro")

    @Test fun cargo_escuro_fonte2x() = gravar("dark", 2f, "cargo_escuro_fonte2x")
}
