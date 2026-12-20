package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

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
 * Capturas da lista de Versões de jornada redesenhada (cartões neutros, menu ⋮, botão "Nova versão" único em
 * verde): Escuro 1, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/versoes-jornada/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class VersoesJornadaCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val vigente = VersaoJornada(
        id = 2, empregoId = 1, dataInicio = LocalDate.of(2025, 1, 1), numeroVersao = 2,
        descricao = "Horário de verão", vigente = true
    )
    private val antiga = VersaoJornada(
        id = 1, empregoId = 1, dataInicio = LocalDate.of(2023, 1, 1), dataFim = LocalDate.of(2024, 12, 31),
        numeroVersao = 1, vigente = false
    )
    private val estado = VersoesJornadaUiState(
        isLoading = false,
        empregoId = 1,
        nomeEmprego = "SIDIA Instituto de Ciência e Tecnologia",
        versoes = listOf(vigente, antiga),
        versaoVigente = vigente,
    )

    private fun gravar(nome: String, fonte: Float, ui: VersoesJornadaUiState = estado) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                VersoesJornadaContent(uiState = ui, onAction = {}, onNavigateBack = {})
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/versoes-jornada/$nome.png")
    }

    @Test fun lista() = gravar("lista", 1f)

    @Test fun lista_fonte2x() = gravar("lista_fonte2x", 2f)

    @Test fun selecao() = gravar("selecao", 1f, estado.copy(versoesSelecionadas = setOf(1L)))

    @Test fun vazio() = gravar("vazio", 1f, VersoesJornadaUiState(isLoading = false, nomeEmprego = "SIDIA"))

    @Test fun confirmar_exclusao() = gravar("confirmar_exclusao", 1f, estado.copy(versaoParaExcluir = antiga))
}
