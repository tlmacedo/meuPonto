package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.presentation.components.CalendarLegend
import br.com.tlmacedo.meuponto.presentation.components.CalendarView
import br.com.tlmacedo.meuponto.presentation.components.ModoLegenda
import br.com.tlmacedo.meuponto.presentation.components.descreverDia
import br.com.tlmacedo.meuponto.presentation.components.marcaDoDiaVisivel
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

/** Célula rica do calendário (Task 11b): alvo de toque de 48dp a 360dp e a frase do leitor de tela. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoryCelulaDiaTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a 360dp cada dia tem alvo de toque de pelo menos 48dp`() {
        composeRule.setContent {
            MeuPontoTheme {
                // Mesmo arranjo da tela: padding lateral de 16dp do ThemedScaffold e a sangria da grade.
                Box(Modifier.padding(horizontal = 16.dp)) {
                    CalendarView(
                        yearMonth = YearMonth.of(2026, 10),
                        diasHistorico = emptyList(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .sangriaGradeCalendario()
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("segunda-feira, 5 de outubro")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `leitor de tela le data, horas, saldo e pendencia numa frase so`() {
        val data = LocalDate.of(2026, 10, 5)
        val info = InfoDiaHistorico(resumoDia = ResumoDia(data = data))

        assertEquals(
            "segunda-feira, 5 de outubro, hoje, com pendência",
            descreverDia(data, info, hoje = true, pendente = true, mostrarConteudo = true)
        )
        assertEquals("segunda-feira, 5 de outubro", descreverDia(data, null, hoje = false, pendente = false, mostrarConteudo = false))
    }

    // --- Task 11b, fix round 1 ---

    private var tocado: LocalDate? = null

    private fun comporGradeDaTela() {
        composeRule.setContent {
            MeuPontoTheme {
                Box(Modifier.padding(horizontal = 16.dp).testTag("tela")) {
                    CalendarView(
                        yearMonth = YearMonth.of(2026, 10),
                        diasHistorico = emptyList(),
                        onDateClick = { tocado = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .sangriaGradeCalendario()
                    )
                }
            }
        }
    }

    @Test
    fun `a 360dp o slot tem exatamente 48dp`() {
        comporGradeDaTela()
        composeRule.onNodeWithContentDescription("segunda-feira, 5 de outubro")
            .assertWidthIsEqualTo(48.dp)
    }

    /** Toques nos 4dp de sangria (fora do padding do pai) chegam ao domingo e ao sábado da borda. */
    @Test
    fun `toque na sangria lateral abre o dia da borda`() {
        comporGradeDaTela()
        val domingo = composeRule.onNodeWithContentDescription("domingo, 4 de outubro")
        val sabado = composeRule.onNodeWithContentDescription("sábado, 10 de outubro")

        domingo.performTouchInput { click(Offset(with(density) { 1.dp.toPx() }, centerY)) }
        assertEquals(LocalDate.of(2026, 10, 4), tocado)

        sabado.performTouchInput { click(Offset(width - with(density) { 1.dp.toPx() }, centerY)) }
        assertEquals(LocalDate.of(2026, 10, 10), tocado)
    }

    @Test
    fun `em Ausencias o toque anuncia Nova ausencia`() {
        composeRule.setContent {
            MeuPontoTheme {
                CalendarView(
                    yearMonth = YearMonth.of(2026, 10),
                    diasHistorico = emptyList(),
                    highlightOnlySpecials = true,
                    rotuloAcao = "Nova ausência"
                )
            }
        }
        composeRule.onNodeWithContentDescription("segunda-feira, 5 de outubro")
            .assert(SemanticsMatcher("rótulo Nova ausência") {
                it.config.getOrNull(SemanticsActions.OnClick)?.label == "Nova ausência"
            })
    }

    @Test
    fun `legenda de Ausencias so lista os tipos realcados`() {
        composeRule.setContent { MeuPontoTheme { CalendarLegend(ModoLegenda.SoEspeciais) } }

        composeRule.onNodeWithText("Férias").assertExists()
        composeRule.onNodeWithText("Feriado").assertExists()
        composeRule.onNodeWithText("Pendência").assertDoesNotExist()
        composeRule.onNodeWithText("Hoje").assertDoesNotExist()
        composeRule.onNodeWithText("Saldo do dia").assertDoesNotExist()
    }

    // --- Destaque do período do resumo ---

    private val dia = LocalDate.of(2026, 10, 5)

    @Test
    fun `descreverDia com marca DENTRO informa que esta no periodo do resumo`() {
        val texto = descreverDia(dia, null, false, false, false, MarcaPeriodo.DENTRO)
        assertEquals("segunda-feira, 5 de outubro, dentro do período do resumo", texto)
    }

    @Test
    fun `descreverDia nas pontas diz primeiro e ultimo dia do periodo`() {
        assertTrue("primeiro dia do período" in descreverDia(dia, null, false, false, false, MarcaPeriodo.PRIMEIRO))
        assertTrue("último dia do período" in descreverDia(dia, null, false, false, false, MarcaPeriodo.ULTIMO))
        val unico = descreverDia(dia, null, false, false, false, MarcaPeriodo.PRIMEIRO_E_ULTIMO)
        assertTrue("primeiro dia do período" in unico && "último dia do período" in unico)
    }

    @Test
    fun `descreverDia com NENHUMA fica igual a frase atual`() {
        assertEquals(
            "segunda-feira, 5 de outubro, hoje, com pendência",
            descreverDia(dia, InfoDiaHistorico(resumoDia = ResumoDia(data = dia)), true, true, true, MarcaPeriodo.NENHUMA)
        )
    }

    @Test
    fun `OtherMonth nunca recebe marca do periodo`() {
        val periodo = PeriodoHistorico(LocalDate.of(2026, 9, 25), LocalDate.of(2026, 10, 24))
        assertEquals(MarcaPeriodo.NENHUMA, marcaDoDiaVisivel(false, LocalDate.of(2026, 9, 28), periodo))
        assertEquals(MarcaPeriodo.PRIMEIRO, marcaDoDiaVisivel(true, LocalDate.of(2026, 9, 25), periodo))
        assertEquals(MarcaPeriodo.NENHUMA, marcaDoDiaVisivel(true, dia, null))
    }

    @Test
    fun `a 360dp a celula na ponta do periodo mantem alvo de toque de 48dp`() {
        composeRule.setContent {
            MeuPontoTheme {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    CalendarView(
                        yearMonth = YearMonth.of(2026, 10),
                        diasHistorico = emptyList(),
                        periodoDestacado = PeriodoHistorico(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5)),
                        modifier = Modifier.fillMaxWidth().sangriaGradeCalendario()
                    )
                }
            }
        }
        composeRule.onNodeWithContentDescription("segunda-feira, 5 de outubro, dentro do período do resumo, último dia do período")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `legenda mostra o item Periodo so com periodo destacado`() {
        composeRule.setContent { MeuPontoTheme { CalendarLegend(ModoLegenda.Historico, comPeriodo = true) } }
        composeRule.onNodeWithText("Período").assertExists()
    }

    @Test
    fun `legenda sem periodo nao mostra o item Periodo`() {
        composeRule.setContent { MeuPontoTheme { CalendarLegend(ModoLegenda.Historico) } }
        composeRule.onNodeWithText("Hoje").assertExists()
        composeRule.onNodeWithText("Período").assertDoesNotExist()
    }

    @Test
    fun `CalendarView com showLegend so mostra Periodo com periodo destacado`() {
        composeRule.setContent {
            MeuPontoTheme {
                CalendarView(
                    yearMonth = YearMonth.of(2026, 10), diasHistorico = emptyList(), showLegend = true,
                    periodoDestacado = PeriodoHistorico(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5))
                )
            }
        }
        composeRule.onNodeWithText("Período").assertExists()
    }
}
