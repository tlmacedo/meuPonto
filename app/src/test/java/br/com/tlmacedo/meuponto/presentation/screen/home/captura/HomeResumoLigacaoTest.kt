package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeAction
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeContent
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeUiState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalTime

/** A ligação entre o estado da Home e o resumo/data novos: contadores, toques e leitor de tela. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HomeResumoLigacaoTest {
    private val composeRule = createComposeRule()

    @get:Rule
    val regras: RuleChain = RuleChain.outerRule(RelogioCongeladoRule()).around(composeRule)

    private val acoes = mutableListOf<HomeAction>()

    private fun abrir(estado: HomeUiState) = composeRule.setContent {
        MeuPontoTheme {
            HomeContent(
                uiState = estado,
                onAction = { acoes += it },
                onNavigateToFotoVisualizacao = {},
                verificarDiaEspecialUseCase = null,
                ausenciaRepository = null,
                onNavigateToPendencias = {},
            )
        }
    }

    /** Dia útil de 8h com as batidas nas horas dadas (considerada = [consideradas], se informada). */
    private fun diaUtil(vararg horas: LocalTime, consideradas: List<LocalTime>? = null): HomeUiState {
        val base = HomeFixtures.entradaAberta()
        val modelo = base.pontosHoje.first()
        return base.copy(
            resumoDia = ResumoDia(data = HomeFixtures.DATA, jornadaPrevistaMinutos = 480),
            pontosHoje = horas.mapIndexed { i, h ->
                modelo.copy(
                    id = i + 1L,
                    dataHora = HomeFixtures.DATA.atTime(h),
                    horaConsiderada = consideradas?.get(i) ?: h,
                )
            },
        )
    }

    private fun existe(texto: String) = composeRule.onNodeWithText(texto).assertExists()

    @Test
    fun `intervalo aberto conta no resumo`() {
        abrir(diaUtil(LocalTime.of(8, 0), LocalTime.of(10, 45)))
        existe("Em intervalo há")
        existe("00:41:11")
        existe("saiu às 10:45")
    }

    @Test
    fun `intervalo aberto com seis horas trabalhadas nao conta`() {
        abrir(diaUtil(LocalTime.of(4, 0), LocalTime.of(10, 45)))
        composeRule.onNodeWithText("Em intervalo há").assertDoesNotExist()
        existe("faltam 01h 15min")
    }

    @Test
    fun `turno aberto conta da hora considerada, como a linha do tempo`() {
        abrir(diaUtil(LocalTime.of(8, 7), consideradas = listOf(LocalTime.of(8, 0))))
        existe("Trabalhado hoje")
        existe("03:26:11")
    }

    @Test
    fun `turno aberto soma o turno da manha ja fechado`() {
        abrir(diaUtil(LocalTime.of(8, 0), LocalTime.of(10, 0), LocalTime.of(11, 0)))
        existe("Trabalhado hoje")
        existe("02:26:11")
    }

    @Test
    fun `alfinete e seta disparam cada um a sua acao`() {
        abrir(HomeFixtures.entradaAberta())
        composeRule.onNodeWithContentDescription("Resumo fixado. Toque para soltar.")
            .performClick()
        composeRule.onNodeWithContentDescription("Recolher para compacto").performClick()
        assertTrue(HomeAction.DefinirResumoBotaoRegistroFixos(false) in acoes)
        assertTrue(HomeAction.DefinirEstiloResumoDia(EstiloResumoDia.COMPACTO) in acoes)
    }

    @Test
    fun `leitor de tela ouve a data por extenso e o toque abre o calendario`() {
        abrir(HomeFixtures.entradaAberta())
        composeRule.onNodeWithContentDescription("Hoje, segunda-feira, 12 de outubro de 2026", useUnmergedTree = true)
            .assertExists()
        composeRule.onNodeWithContentDescription("Hoje, segunda-feira, 12 de outubro de 2026")
            .performClick()
        assertTrue(HomeAction.AbrirDatePicker in acoes)
    }
}
