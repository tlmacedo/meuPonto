package br.com.tlmacedo.meuponto.presentation.screen.history.captura

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import br.com.tlmacedo.meuponto.presentation.components.ads.AdsViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryContent
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryUiState
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.HomeConfig
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.RelogioCongeladoRule
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Baseline do Histórico: 4 cenários (calendário, lista, vazio, carregando) em claro, escuro,
 * fonte 2x a 360dp e tablet paisagem. Rede de segurança da refatoração da Onda 1B.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoricoCapturaTest {
    private val relogio = RelogioCongeladoRule()
    private val composeRule = createComposeRule()

    // O relógio precisa estar congelado antes de a composição começar.
    @get:Rule
    val regras: RuleChain = RuleChain.outerRule(relogio).around(composeRule)

    /**
     * O ThemedScaffold do Histórico chama hiltViewModel() (AdBannerHost), que exige uma Activity Hilt.
     * Este dono já traz um AdsViewModel falso no store; sem HasDefaultViewModelProviderFactory o
     * hiltViewModel() cai no store e devolve o falso. Anúncios ficam desligados em debug.
     */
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

    private fun capturar(nome: String, estado: HistoryUiState, config: HomeConfig, tema: String = "light") {
        RuntimeEnvironment.setQualifiers(config.qualifiers)
        RuntimeEnvironment.setFontScale(config.fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides donoSemHilt) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        val conteudo: @Composable () -> Unit = { Historico(estado) }
                        if (config.comCascaDoAparelho) CascaDoAparelho(conteudo) else conteudo()
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("$DIRETORIO/$nome.png")
    }

    @Composable
    private fun Historico(estado: HistoryUiState) {
        HistoryContent(
            uiState = estado,
            onNavigateBack = {},
            onNavigateToDay = {},
            onNovaAusencia = {},
            onNovoFeriado = {},
            onNavigateToGraficos = {},
            onPeriodoAnterior = {},
            onProximoPeriodo = {},
            onIrParaAtual = {},
            onFiltroSelecionado = {},
            onToggleDiaExpandido = {},
            onToggleResumoExpandido = {},
            onSaveResumoPeriodoItems = { _, _ -> },
            onToggleVisualizacao = {},
            onLimparFiltros = {},
            onExportar = {},
            onTogglePeriodoSelection = {},
            onShowPeriodoSelector = {},
            onDismissDragTip = {},
        )
    }

    /** Mesma casca do aparelho da Home: teto de 840dp e padding lateral do TelaAdaptativa. */
    @Composable
    private fun CascaDoAparelho(conteudo: @Composable () -> Unit) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(modifier = Modifier.widthIn(max = LARGURA_MAXIMA_APP).fillMaxSize()) {
                TelaAdaptativa(tipo = TipoConteudo.Painel) { conteudo() }
            }
        }
    }

    private fun todas(cenario: String, estado: HistoryUiState, config: HomeConfig) =
        capturar("${cenario}_${config.rotulo}", estado, config)

    // --- calendário ---
    @Test fun calendario_claro() = todas("calendario", HistoricoFixtures.calendario(), HomeConfig.TELEFONE)
    @Test fun calendario_escuro() =
        capturar("calendario_escuro", HistoricoFixtures.calendario(), HomeConfig.TELEFONE, tema = "dark")
    @Test fun calendario_fonte2x() = todas("calendario", HistoricoFixtures.calendario(), HomeConfig.FONTE_GRANDE)
    @Test fun calendario_tabletPaisagem() = todas("calendario", HistoricoFixtures.calendario(), HomeConfig.TABLET_PAISAGEM)

    // --- lista ---
    @Test fun lista_claro() = todas("lista", HistoricoFixtures.lista(), HomeConfig.TELEFONE)
    @Test fun lista_escuro() = capturar("lista_escuro", HistoricoFixtures.lista(), HomeConfig.TELEFONE, tema = "dark")
    @Test fun lista_fonte2x() = todas("lista", HistoricoFixtures.lista(), HomeConfig.FONTE_GRANDE)
    @Test fun lista_tabletPaisagem() = todas("lista", HistoricoFixtures.lista(), HomeConfig.TABLET_PAISAGEM)

    // --- vazio ---
    @Test fun vazio_claro() = todas("vazio", HistoricoFixtures.vazio(), HomeConfig.TELEFONE)
    @Test fun vazio_escuro() = capturar("vazio_escuro", HistoricoFixtures.vazio(), HomeConfig.TELEFONE, tema = "dark")
    @Test fun vazio_fonte2x() = todas("vazio", HistoricoFixtures.vazio(), HomeConfig.FONTE_GRANDE)
    @Test fun vazio_tabletPaisagem() = todas("vazio", HistoricoFixtures.vazio(), HomeConfig.TABLET_PAISAGEM)

    // --- carregando ---
    @Test fun carregando_claro() = todas("carregando", HistoricoFixtures.carregando(), HomeConfig.TELEFONE)
    @Test fun carregando_escuro() =
        capturar("carregando_escuro", HistoricoFixtures.carregando(), HomeConfig.TELEFONE, tema = "dark")
    @Test fun carregando_fonte2x() = todas("carregando", HistoricoFixtures.carregando(), HomeConfig.FONTE_GRANDE)
    @Test fun carregando_tabletPaisagem() = todas("carregando", HistoricoFixtures.carregando(), HomeConfig.TABLET_PAISAGEM)

    companion object {
        const val DIRETORIO = "src/test/snapshots/historico"
        val LARGURA_MAXIMA_APP = 840.dp
    }
}
