package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * C-138: a exclusão pela Home envia o motivo digitado, que é o que fica na auditoria.
 *
 * Janela larga de propósito: no Robolectric, AlertDialog com campo de texto não fica ocioso abaixo de 600dp
 * (ver DocumentosFeriasCapturaTest). Aqui só se confere a ação enviada, não o visual.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w800dp-h1280dp-xhdpi")
class HomeDialogoExclusaoTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `confirmar a exclusao envia o motivo digitado`() {
        val acoes = mutableListOf<HomeAction>()
        val ponto = Ponto(
            id = 7,
            empregoId = 5,
            dataHora = LocalDateTime.of(2026, 12, 30, 8, 0),
            horaConsiderada = LocalTime.of(8, 0)
        )
        compose.setContent {
            MeuPontoTheme(temaForcado = "light") {
                HomeDialogoExclusao(modal = ExclusaoModalState(ponto), onAction = { acoes.add(it) })
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("Registro em duplicidade")
        compose.onNodeWithText("Mover").performClick()

        assertEquals(
            listOf<HomeAction>(HomeAction.ConfirmarExclusaoModal(7, "Registro em duplicidade")),
            acoes
        )
    }
}
