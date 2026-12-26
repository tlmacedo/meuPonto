package br.com.tlmacedo.meuponto.presentation.screen.conciliacao.captura

import br.com.tlmacedo.meuponto.R
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextInput
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoAction
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoContent
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoUiState
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.CorpoDialogoReverter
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
                    ConciliacaoContent(uiState = estado, onAction = { acoes += it }, onNavigateBack = {}, onReprocessar = {})
                }
            }
        }
    }

    @Test
    fun `Aplicar fica desabilitado sem previa`() {
        mostrar(ConciliacaoFixtures.diaAberto.copy(decisoesForm = ConciliacaoFixtures.diaComPrevia.decisoesForm))
        composeRule.onNodeWithText("Aplicar conciliação").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `Aplicar habilita com previa vigente e dispara a acao`() {
        mostrar(ConciliacaoFixtures.diaComPrevia)
        composeRule.onNodeWithText("Aplicar conciliação").performScrollTo().assertIsEnabled().performClick()
        assertEquals(listOf<ConciliacaoAction>(ConciliacaoAction.Aplicar), acoes)
    }

    @Test
    fun `Aplicar fica desabilitado enquanto ocupado`() {
        mostrar(ConciliacaoFixtures.diaComPrevia.copy(ocupado = true))
        composeRule.onNodeWithText("Aplicar conciliação").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `previa mostra o aviso de simulacao e o banco antes e depois`() {
        mostrar(ConciliacaoFixtures.diaComPrevia)
        composeRule.onNodeWithText(
            ApplicationProvider.getApplicationContext<Context>().getString(R.string.conc_aviso_previa)
        ).performScrollTo()
        composeRule.onNodeWithText("+05h 50min").assertExists()
        composeRule.onNodeWithText("+07h 38min").assertExists()
        composeRule.onNodeWithText("Efeito líquido no banco").assertExists()
        // "+01h 48min" aparece na diferença do dia e no efeito líquido.
        assertEquals(2, composeRule.onAllNodesWithText("+01h 48min").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("+01h 48min no banco").assertExists() // efeito do movimento
    }

    @Test
    fun `previa distingue restituido, tolerancia revertida e pago`() {
        val base = ConciliacaoFixtures.diaComPrevia
        val m = base.previa!!.movimentos.first()
        val movimentos = listOf(
            m,
            m.copy(tipo = TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, categoria = CategoriaHora.TOLERANCIA, minutos = 10, chaveIdempotencia = "b"),
            m.copy(tipo = TipoMovimentoConciliacao.PAGO, minutos = 30, chaveIdempotencia = "c")
        )
        mostrar(base.copy(previa = base.previa!!.copy(movimentos = movimentos)))
        composeRule.onNodeWithText("+01h 48min no banco").performScrollTo().assertExists()
        composeRule.onNodeWithText("-00h 10min no banco").assertExists()
        composeRule.onNodeWithText("Sem efeito no banco").assertExists()
    }

    @Test
    fun `erro de acao fica visivel junto da area fixa e some do corpo rolavel`() {
        mostrar(ConciliacaoFixtures.diaComPrevia.copy(mensagemErro = "A prévia não tem movimentos para aplicar."))
        composeRule.onNodeWithText("A prévia não tem movimentos para aplicar.").assertIsDisplayed()
        composeRule.onNodeWithText("Dispensar aviso").performClick()
        assertEquals(listOf<ConciliacaoAction>(ConciliacaoAction.LimparErro), acoes)
    }

    @Test
    fun `falha ao calcular a divergencia mostra o erro e nao o convite de registrar extrato`() {
        mostrar(ConciliacaoFixtures.diaAberto.copy(divergencia = null, extratoRegistrado = emptyList(), erroDivergencia = "Leitura falhou."))
        composeRule.onNodeWithText("Não foi possível calcular a divergência").assertExists()
        composeRule.onNodeWithText("Leitura falhou.").assertExists()
        composeRule.onNodeWithText("Registre o extrato oficial para comparar com o app.").assertDoesNotExist()
    }

    @Test
    fun `carregando o dia desabilita os botoes de gravacao`() {
        val s = ConciliacaoFixtures.diaComPrevia.copy(carregandoDia = true)
        assertTrue(s.bloqueado)
        assertTrue(!s.podeAplicar)
    }

    @Test
    fun `dialogo de reverter mostra o resumo e exige justificativa`() {
        val mov = ConciliacaoFixtures.diaComAplicado.movimentos.first()
        val confirmados = mutableListOf<String>()
        composeRule.setContent {
            MeuPontoTheme { CorpoDialogoReverter(mov, onConfirmar = { confirmados += it }, onCancelar = {}) }
        }
        composeRule.onNodeWithText("Restituído · Diurna · 01h 48min").assertExists()
        composeRule.onNodeWithText("Efeito atual: +01h 48min no banco").assertExists()
        composeRule.onNodeWithText("Ao reverter: -01h 48min no banco (ajuste inverso).").assertExists()
        composeRule.onAllNodes(hasText("Reverter") and hasClickAction()).onFirst().assertIsNotEnabled()
        // O campo padrão junta rótulo e valor num nó só; a digitação vai no nó que aceita texto.
        composeRule.onNode(hasSetTextAction()).performTextInput("  Erro de digitação ")
        composeRule.onAllNodes(hasText("Reverter") and hasClickAction()).onFirst().assertIsEnabled().performClick()
        assertEquals(listOf("Erro de digitação"), confirmados)
    }

    @Test
    fun `dialogo de reverter de movimento sem efeito no banco avisa que nao ha ajuste`() {
        val mov = ConciliacaoFixtures.diaComAplicado.movimentos.first().copy(tipo = TipoMovimentoConciliacao.PAGO)
        composeRule.setContent { MeuPontoTheme { CorpoDialogoReverter(mov, onConfirmar = {}, onCancelar = {}) } }
        composeRule.onNodeWithText("Efeito atual: Sem efeito no banco").assertExists()
        composeRule.onNodeWithText("Ao reverter: nenhum ajuste no banco; o movimento só deixa de valer.").assertExists()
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
        // O cartão mostra só o dia do mês (o mês está na navegação): "15" + "QUI".
        composeRule.onNodeWithText("15").performClick()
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
    fun `erro de acao na lista (dia futuro) fica visivel e pode ser dispensado`() {
        mostrar(ConciliacaoFixtures.lista.copy(mensagemErro = "Não é possível conciliar um dia futuro."))
        composeRule.onNodeWithText("Não é possível conciliar um dia futuro.").assertIsDisplayed()
        composeRule.onNodeWithText("Dispensar aviso").performClick()
        assertEquals(listOf<ConciliacaoAction>(ConciliacaoAction.LimparErro), acoes)
    }

    @Test
    fun `sem retido pendente a tela explica por que nao ha sugestao`() {
        val dia = ConciliacaoFixtures.diaAberto
        mostrar(dia.copy(divergencia = dia.divergencia!!.copy(retidoPendenteMin = 0)))
        composeRule.onNodeWithText("Sem retido pendente neste dia; registre decisão manual se necessário.").performScrollTo().assertExists()
        composeRule.onNodeWithText("Usar sugestão").assertDoesNotExist()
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

    @Test
    fun `bloco de simulacao mostra valores, aviso fixo e divergencia informativa sem acao de gravar`() {
        mostrar(ConciliacaoFixtures.diaComContracheque)
        composeRule.onNodeWithText("Simulação (estimativa)").performScrollTo().assertExists()
        composeRule.onNodeWithText("Simulação: estimativa, não substitui o contracheque.").assertExists()
        composeRule.onNodeWithText("R$ 159,75").assertExists()
        composeRule.onNodeWithText("R$ 17,50").assertExists()
        composeRule.onNodeWithText("R$ 177,25").assertExists()
        composeRule.onNodeWithText("Divergência com o contracheque").assertExists()
        composeRule.onNodeWithText("Contracheque (R$)", substring = true).assertExists()
        // Digitar só dispara a ação de texto; nenhuma ação de gravação.
        // Só o contracheque é editável aqui; o valor aparece no formato do idioma do aparelho (R$ 180,00 / $180.00).
        composeRule.onNode(hasSetTextAction()).performTextInput("1")
        assertTrue(acoes.all { it is ConciliacaoAction.AlterarContracheque })
    }

    @Test
    fun `sem minutos PAGO o bloco de simulacao nao aparece`() {
        mostrar(ConciliacaoFixtures.diaAberto)
        composeRule.onNodeWithText("Simulação (estimativa)").assertDoesNotExist()
    }

    @Test
    fun `sem cargo o campo de salario para simular aparece`() {
        mostrar(ConciliacaoFixtures.diaPedeSalario)
        composeRule.onNodeWithText("Salário para simular", substring = true).performScrollTo().assertExists()
        composeRule.onNodeWithText("Contracheque (R$)", substring = true).assertDoesNotExist()
    }
}
