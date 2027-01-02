package br.com.tlmacedo.meuponto.presentation.screen.editponto

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * C-149 na tela de edição: girar o aparelho não fecha a janela de excluir nem apaga o motivo.
 *
 * Janela larga de propósito (ver ExcluirPontoDialogTest).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR-w800dp-h1280dp-xhdpi")
class EditPontoScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val ponto = Ponto(
        id = 7,
        empregoId = 1,
        dataHora = LocalDateTime.of(2026, 10, 12, 8, 2),
        horaConsiderada = LocalTime.of(8, 2)
    )

    private val viewModel = mockk<EditPontoViewModel>(relaxed = true) {
        every { uiState } returns MutableStateFlow(
            EditPontoUiState(
                ponto = ponto,
                empregoSelecionado = Emprego(id = 1, nome = "Empresa Exemplo"),
                data = ponto.dataHora.toLocalDate(),
                hora = ponto.dataHora.toLocalTime()
            )
        )
    }

    @Test
    fun `girar a tela mantem a janela de excluir aberta com o motivo`() {
        val restauracao = StateRestorationTester(compose)
        restauracao.setContent {
            MeuPontoTheme(temaForcado = "light") { EditPontoScreen(onNavigateBack = {}, viewModel = viewModel) }
        }
        val campoDoMotivo = hasSetTextAction() and hasAnyAncestor(isDialog())
        // A barra do topo compõe as ações duas vezes (uma só para medir); a primeira é a que aparece.
        compose.onAllNodesWithContentDescription("Excluir").onFirst().assertIsDisplayed().performClick()
        compose.onNode(campoDoMotivo).performTextInput("Registro em duplicidade")

        restauracao.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Mover para a Lixeira?").assertExists()
        compose.onNode(campoDoMotivo).assertTextContains("Registro em duplicidade")
        compose.onNodeWithText("Mover").assertIsEnabled()
    }
}
