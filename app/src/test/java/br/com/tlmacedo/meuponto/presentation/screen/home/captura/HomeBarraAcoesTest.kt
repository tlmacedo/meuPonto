package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeAction
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeBarraAcoes
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeBotoesFlutuantes
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeUiState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Ligação da barra fixa e do menu do "+" com o estado e as ações da Home. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HomeBarraAcoesTest {
    private val composeRule = createComposeRule()

    @get:Rule
    val regras: RuleChain = RuleChain.outerRule(RelogioCongeladoRule()).around(composeRule)

    private val acoes = mutableListOf<HomeAction>()
    private var alternou = 0
    private var menu: Boolean? = null

    private fun barra(estado: HomeUiState, menuAberto: Boolean = false) = composeRule.setContent {
        MeuPontoTheme { HomeBarraAcoes(estado, { acoes += it }, menuAberto, { alternou++ }) }
    }

    @Test
    fun `hoje mostra o relogio e registra ao tocar`() {
        barra(HomeFixtures.diaNormal())
        composeRule.onNodeWithText("11:26:11", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Registrar entrada").performClick()
        assertThat(acoes).containsExactly(HomeAction.RegistrarPontoAgora)
    }

    @Test
    fun `dia passado diz o dia no lugar do relogio`() {
        barra(HomeFixtures.diaNormal().copy(dataSelecionada = HomeFixtures.DATA.minusDays(3)))
        composeRule.onNodeWithText("no dia 09/10", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("11:26:11", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `sem poder registrar fica indisponivel mas o mais continua`() {
        barra(HomeFixtures.semPoderRegistrar())
        composeRule.onNodeWithText("Indisponível", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Registrar entrada").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Adicionar").performClick()
        assertThat(alternou).isEqualTo(1)
    }

    @Test
    fun `item do menu fecha o menu e despacha a acao`() {
        composeRule.setContent {
            MeuPontoTheme {
                HomeBotoesFlutuantes(HomeFixtures.diaNormal(), true, true, { menu = it }, false, { acoes += it })
            }
        }
        composeRule.onNodeWithText("Registrar feriado").performClick()
        assertThat(menu).isFalse()
        assertThat(acoes).containsExactly(HomeAction.AdicionarFeriado)
    }
}
