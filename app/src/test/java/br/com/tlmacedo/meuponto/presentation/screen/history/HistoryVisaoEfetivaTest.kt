// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryVisaoEfetivaTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import br.com.tlmacedo.meuponto.presentation.components.ads.AdsViewModel
import br.com.tlmacedo.meuponto.presentation.screen.history.captura.HistoricoFixtures
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.RelogioCongeladoRule
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Prova a visão efetiva do Histórico: com preferência Calendário, fonte grande mostra a Lista
 * (o menu mostra o item desabilitado "Calendário indisponível nesta tela", texto neutro que vale
 * também para largura < 360 dp); com fonte normal mantém o Calendário. O seletor continua
 * disponível em ambos os casos.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h900dp-xxhdpi")
class HistoryVisaoEfetivaTest {
    private val relogio = RelogioCongeladoRule()
    private val composeRule = createComposeRule()

    @get:Rule
    val regras: RuleChain = RuleChain.outerRule(relogio).around(composeRule)

    private val donoSemHilt: ViewModelStoreOwner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore().also { store ->
            val falso = mockk<AdsViewModel>(relaxed = true) {
                every { podeExibirAnuncios } returns MutableStateFlow(false)
            }
            val fabrica = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = falso as T
            }
            ViewModelProvider(store, fabrica)[AdsViewModel::class.java]
        }
    }

    private var alternancias = 0

    private fun exibir(fontScale: Float) {
        RuntimeEnvironment.setFontScale(fontScale)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "light") {
                CompositionLocalProvider(LocalViewModelStoreOwner provides donoSemHilt) {
                    HistoryContent(
                        uiState = HistoricoFixtures.calendario(), // preferência = Calendário
                        onNavigateBack = {}, onNavigateToDay = {}, onEditarFeriado = {}, onEditarAusencia = {}, onNovaAusencia = {}, onNovoFeriado = {},
                        onNavigateToGraficos = {}, onIrParaHoje = {}, onDefinirDiaVisivel = {},
                        onCarregarMesAnterior = {}, onCarregarProximoMes = {}, onFiltroSelecionado = {},
                        onAbrirDia = {}, onFecharDia = {}, onToggleResumoExpandido = {},
                        onSaveResumoPeriodoItems = { _, _ -> },
                        onToggleVisualizacao = { alternancias++ },
                        onLimparFiltros = {}, onExportar = {}, onDismissDragTip = {},
                    )
                }
            }
        }
        composeRule.onNodeWithContentDescription("Mais opções").performClick()
    }

    @Test
    fun `fonte 2x com preferencia calendario mostra a lista e o item fica desabilitado`() {
        exibir(2.0f)
        val item = composeRule.onNodeWithText("Calendário indisponível nesta tela")
        item.assertIsDisplayed()
        item.assertIsNotEnabled()
        item.performClick()
        assertEquals(0, alternancias)
    }

    @Test
    fun `fonte normal com preferencia calendario mantem o calendario e o item habilitado`() {
        exibir(1.0f)
        composeRule.onNodeWithText("Ver Lista").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText("Ver Calendário").assertDoesNotExist()
        composeRule.onNodeWithText("Ver Lista").performClick()
        assertEquals(1, alternancias)
    }
}
