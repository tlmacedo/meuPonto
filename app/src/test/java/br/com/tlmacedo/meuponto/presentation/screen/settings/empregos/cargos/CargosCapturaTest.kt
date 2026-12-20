package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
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
 * Capturas da lista de Cargos e Salários redesenhada (cartões neutros, menu ⋮, botão "Novo cargo" único em verde):
 * Escuro 1, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/cargos/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class CargosCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val atual = HistoricoCargo(
        id = 1, empregoId = 1, funcao = "Dev SW IV", salarioInicial = 8000.0,
        dataInicio = LocalDate.of(2024, 1, 1)
    )
    private val anterior = HistoricoCargo(
        id = 2, empregoId = 1, funcao = "Desenvolvedor Android Pleno", salarioInicial = 6000.0,
        dataInicio = LocalDate.of(2022, 1, 1), dataFim = LocalDate.of(2023, 12, 31)
    )
    private val estado = CargosUiState(
        isLoading = false,
        nomeEmprego = "SIDIA Instituto de Ciência e Tecnologia",
        cargos = listOf(atual, anterior),
        cargoAtual = atual,
        ajustesPorCargo = mapOf(
            1L to listOf(
                AjusteSalarial(id = 1, historicoCargoId = 1, dataAjuste = LocalDate.of(2024, 7, 1), novoSalario = 8500.0),
                AjusteSalarial(id = 2, historicoCargoId = 1, dataAjuste = LocalDate.of(2025, 7, 1), novoSalario = 9000.0),
            )
        ),
        salarioAtualPorCargo = mapOf(1L to 9000.0),
    )

    private fun gravar(nome: String, fonte: Float, ui: CargosUiState = estado) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CargosContent(
                    uiState = ui, onAction = {}, onNavigateBack = {},
                    snackbarHostState = remember { SnackbarHostState() },
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/cargos/$nome.png")
    }

    @Test fun lista() = gravar("lista", 1f)

    @Test fun lista_fonte2x() = gravar("lista_fonte2x", 2f)

    @Test fun vazio() = gravar("vazio", 1f, CargosUiState(isLoading = false, nomeEmprego = "SIDIA"))

    @Test fun confirmar_exclusao() = gravar("confirmar_exclusao", 1f, estado.copy(cargoParaExcluir = anterior))
}
