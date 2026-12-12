package br.com.tlmacedo.meuponto.presentation.screen.conciliacao.captura

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoAction
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoContent
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoUiState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Interação da tela de conciliação sem ViewModel: botões habilitados, navegação do mês e ações disparadas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h2400dp-xxhdpi")
class ConciliacaoContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val acoes = mutableListOf<ConciliacaoAction>()

    private fun mostrar(estado: ConciliacaoUiState, modifier: Modifier = Modifier) {
        composeRule.setContent {
            MeuPontoTheme {
                androidx.compose.foundation.layout.Box(modifier) {
                    ConciliacaoContent(uiState = estado, onAction = { acoes += it }, onNavigateBack = {})
                }
            }
        }
    }

    @Test
    fun `Aplicar fica desabilitado sem previa`() {
        mostrar(ConciliacaoFixtures.diaAberto.copy(decisoesForm = ConciliacaoFixtures.diaComPrevia.decisoesForm))
        composeRule.onNodeWithText("Aplicar").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `Aplicar habilita com previa vigente e dispara a acao`() {
        mostrar(ConciliacaoFixtures.diaComPrevia)
        composeRule.onNodeWithText("Aplicar").performScrollTo().assertIsEnabled().performClick()
        assertEquals(listOf<ConciliacaoAction>(ConciliacaoAction.Aplicar), acoes)
    }

    @Test
    fun `Aplicar fica desabilitado enquanto ocupado`() {
        mostrar(ConciliacaoFixtures.diaComPrevia.copy(ocupado = true))
        composeRule.onNodeWithText("Aplicar").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `previa mostra o aviso de simulacao e o banco antes e depois`() {
        mostrar(ConciliacaoFixtures.diaComPrevia)
        composeRule.onNodeWithText(ConciliacaoUiState.AVISO_PREVIA).performScrollTo()
        composeRule.onNodeWithText("+05h 50min").assertExists()
        composeRule.onNodeWithText("+07h 38min").assertExists()
    }

    @Test
    fun `mes proximo fica desabilitado no mes corrente`() {
        mostrar(ConciliacaoFixtures.lista.copy(podeAvancarMes = false))
        composeRule.onNodeWithContentDescription("Próximo mês").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Mês anterior").assertIsEnabled()
    }

    @Test
    fun `mes proximo habilita em mes passado e navega`() {
        mostrar(ConciliacaoFixtures.lista.copy(podeAvancarMes = true))
        composeRule.onNodeWithContentDescription("Próximo mês").assertIsEnabled().performClick()
        assertEquals(listOf<ConciliacaoAction>(ConciliacaoAction.MesProximo), acoes)
    }

    @Test
    fun `lista mostra app oficial e diferenca do dia 15 e abre o dia`() {
        mostrar(ConciliacaoFixtures.lista)
        composeRule.onNodeWithText("01h 48min", substring = true).assertExists()
        composeRule.onNodeWithText("03h 36min").assertExists()
        composeRule.onNodeWithText("+01h 48min").assertExists()
        composeRule.onNodeWithText("15/10/2026", substring = true).performClick()
        assertEquals(listOf<ConciliacaoAction>(ConciliacaoAction.AbrirDia(LocalDate.of(2026, 10, 15))), acoes)
    }

    @Test
    fun `lista vazia mostra a mensagem`() {
        mostrar(ConciliacaoFixtures.listaVazia)
        composeRule.onNodeWithText("Nenhum dia com retido ou divergência neste mês").assertExists()
    }

    @Test
    fun `erro da lista oferece Tentar de novo`() {
        mostrar(ConciliacaoFixtures.listaComErro)
        composeRule.onNodeWithText("Não foi possível carregar os dias do mês.").assertExists()
        composeRule.onNodeWithText("Tentar de novo").performClick()
        assertEquals(listOf<ConciliacaoAction>(ConciliacaoAction.Recarregar), acoes)
    }

    @Test
    fun `sugestao aparece com a categoria como hipotese e Usar sugestao dispara a acao`() {
        mostrar(ConciliacaoFixtures.diaAberto)
        composeRule.onNodeWithText("Sugestão").performScrollTo().assertExists()
        composeRule.onNodeWithText("hipótese", substring = true).assertExists()
        composeRule.onNodeWithText("Usar sugestão").performScrollTo().performClick()
        assertEquals(listOf<ConciliacaoAction>(ConciliacaoAction.UsarSugestao), acoes)
    }

    @Test
    fun `a 328dp com fonte 2x nenhum texto passa da largura`() {
        RuntimeEnvironment.setQualifiers("w328dp-h4800dp-xxhdpi")
        RuntimeEnvironment.setFontScale(2.0f)
        mostrar(ConciliacaoFixtures.diaComPrevia, Modifier.width(328.dp))
        val larguraPx = 328f * RuntimeEnvironment.getApplication().resources.displayMetrics.density
        val textos = composeRule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes()
        assertTrue("sem textos na tela", textos.isNotEmpty())
        textos.forEach { no ->
            val limites: Rect = no.boundsInRoot
            assertTrue("texto fora da largura: ${no.config} $limites", limites.right <= larguraPx + 1f)
        }
    }
}
