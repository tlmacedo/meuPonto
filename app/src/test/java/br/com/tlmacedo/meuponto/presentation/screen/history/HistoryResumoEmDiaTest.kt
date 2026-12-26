package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Ruling 10 fora do cabeçalho (Task 11b, fix I2): a folha de detalhes e as contagens da folha de
 * filtros só mostram números quando o resumo já é o do mês de RH à vista.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoryResumoEmDiaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val resumoDeOutubro = ResumoPeriodo(diasUteis = 22, diasCompletos = 5, totalDiasPeriodo = 31)

    /** Dia à vista em novembro, resumo ainda de outubro. */
    private val estadoDesatualizado = HistoryUiState(
        diaVisivel = LocalDate.of(2026, 11, 15),
        resumoPeriodo = resumoDeOutubro,
        periodoDoResumo = PeriodoHistorico(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))
    )

    @Test
    fun `folha de detalhes com resumo de outro mes nao mostra os numeros`() {
        composeRule.setContent {
            MeuPontoTheme {
                HistoryResumoDetalhesFolha(estadoDesatualizado, { _, _ -> }, {}, {}, {})
            }
        }

        composeRule.onNodeWithText("Atualizando o resumo deste mês…").assertExists()
        composeRule.onNodeWithText("Resumo do Período").assertDoesNotExist()
    }

    @Test
    fun `chips sem contagem enquanto o resumo e de outro mes`() {
        val opcoes = buildHistoryFilterOptions(resumoDeOutubro, emptySet(), comContagem = false)

        assertTrue(opcoes.all { it.count == 0 })
        assertTrue(opcoes.none { "•" in it.sheetLabel(recursosHistorico.getString(it.labelRes)) })
    }

    @Test
    fun `chips com contagem quando o resumo e do mes a vista`() {
        val opcoes = buildHistoryFilterOptions(resumoDeOutubro, emptySet())

        assertTrue(opcoes.first { it.filtro == FiltroHistorico.UTEIS }.let { it.sheetLabel(recursosHistorico.getString(it.labelRes)) }.endsWith("• 22"))
    }
}
