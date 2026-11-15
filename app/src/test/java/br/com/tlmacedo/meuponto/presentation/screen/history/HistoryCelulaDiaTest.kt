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
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assertIsDisplayed
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.components.CalendarDay
import java.time.LocalDateTime
import java.time.LocalTime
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
    fun `descreverDia na fronteira de outro periodo nao diz que esta no periodo do resumo`() {
        val frase = descreverDia(dia, null, false, false, false, MarcaPeriodo.ULTIMO, periodoDestacadoNoDia = false)
        assertTrue("fim do mês de RH" in frase)
        assertTrue("dentro do período do resumo" !in frase)
        val destacado = descreverDia(dia, null, false, false, false, MarcaPeriodo.ULTIMO)
        assertTrue("dentro do período do resumo" in destacado)
    }

    @Test
    fun `descreverDia no ciclo do banco diz inicio e fim do ciclo`() {
        assertTrue("início do ciclo do banco" in descreverDia(dia, null, false, false, false, MarcaPeriodo.PRIMEIRO, periodoEhCiclo = true))
        assertTrue("fim do ciclo do banco" in descreverDia(dia, null, false, false, false, MarcaPeriodo.ULTIMO, periodoEhCiclo = true))
    }

    @Test
    fun `descreverDia nas pontas diz inicio e fim do periodo`() {
        assertTrue("início do mês de RH" in descreverDia(dia, null, false, false, false, MarcaPeriodo.PRIMEIRO))
        assertTrue("fim do mês de RH" in descreverDia(dia, null, false, false, false, MarcaPeriodo.ULTIMO))
        val unico = descreverDia(dia, null, false, false, false, MarcaPeriodo.PRIMEIRO_E_ULTIMO)
        assertTrue("início do mês de RH" in unico && "fim do mês de RH" in unico)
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
        composeRule.onNodeWithContentDescription("segunda-feira, 5 de outubro, dentro do período do resumo, fim do mês de RH")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `legenda mostra o item Periodo so com periodo destacado`() {
        composeRule.setContent { MeuPontoTheme { CalendarLegend(ModoLegenda.Historico, comPeriodo = true) } }
        composeRule.onNodeWithText("Mês de RH").assertExists()
    }

    @Test
    fun `legenda do ciclo do banco mostra Ciclo do banco`() {
        composeRule.setContent { MeuPontoTheme { CalendarLegend(ModoLegenda.Historico, comPeriodo = true, periodoEhCiclo = true) } }
        composeRule.onNodeWithText("Ciclo do banco").assertExists()
        composeRule.onNodeWithText("Mês de RH").assertDoesNotExist()
    }

    @Test
    fun `legenda sem periodo nao mostra o item Periodo`() {
        composeRule.setContent { MeuPontoTheme { CalendarLegend(ModoLegenda.Historico) } }
        composeRule.onNodeWithText("Hoje").assertExists()
        composeRule.onNodeWithText("Mês de RH").assertDoesNotExist()
        composeRule.onNodeWithText("Ciclo do banco").assertDoesNotExist()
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
        composeRule.onNodeWithText("Mês de RH").assertExists()
    }

    // --- Célula com banco acumulado, categoria e sigla do feriado ---

    private val diaCelula = LocalDate.of(2026, 10, 20)

    private fun infoCelula(comPontos: Boolean, feriado: Feriado? = null): InfoDiaHistorico {
        val pontos = if (comPontos) {
            listOf(Ponto(empregoId = 1L, dataHora = LocalDateTime.of(diaCelula, LocalTime.of(8, 0)), horaConsiderada = LocalTime.of(8, 0)))
        } else emptyList()
        return InfoDiaHistorico(
            resumoCompleto = ResumoDiaCompleto(
                data = diaCelula,
                resumoDia = ResumoDia(data = diaCelula),
                pontos = pontos,
                feriado = feriado
            )
        )
    }

    private fun comporCelula(
        info: InfoDiaHistorico,
        banco: Boolean = true,
        acumulado: Int? = 90,
        fontScale: Float = 1f
    ) {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                MeuPontoTheme {
                    Box(Modifier.padding(16.dp).width(48.dp).height(60.dp)) {
                        CalendarDay(
                            date = diaCelula,
                            infoDia = info,
                            isMuted = false,
                            isCurrentMonth = true,
                            highlightOnlySpecials = false,
                            isSpecial = info.temFeriado,
                            bancoHabilitado = banco,
                            bancoAcumuladoMinutos = acumulado,
                            onClick = {}
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `dia com pontos mostra a terceira linha do banco e a frase do leitor`() {
        comporCelula(infoCelula(comPontos = true))
        composeRule.onNodeWithText("(+1h30)", useUnmergedTree = true).assertExists()
        composeRule.onNode(hasContentDescription("banco acumulado", substring = true)).assertExists()
    }

    @Test
    fun `com fonte 1_5 a terceira linha some e as horas permanecem`() {
        val info = infoCelula(comPontos = true)
        comporCelula(info, fontScale = 1.5f)
        composeRule.onNodeWithText("(+1h30)", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText(info.horasTrabalhadasFormatadas, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `acumulado nulo mostra traco e a frase diz banco indisponivel`() {
        comporCelula(infoCelula(comPontos = true), acumulado = null)
        composeRule.onNodeWithText("—", useUnmergedTree = true).assertExists()
        composeRule.onNode(hasContentDescription("banco indisponível", substring = true)).assertExists()
    }

    @Test
    fun `feriado nacional sem pontos mostra tipo e nome curto e a frase cita tipo`() {
        comporCelula(infoCelula(comPontos = false, feriado = Feriado(nome = "Independência", tipo = TipoFeriado.NACIONAL)))
        composeRule.onNodeWithText("Feriado", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Indep.", useUnmergedTree = true).assertExists()
        composeRule.onNode(hasContentDescription("feriado Independência, ${TipoFeriado.NACIONAL.descricao}", substring = true)).assertExists()
    }

    @Test
    fun `saldo do dia zero mantem so horas e banco`() {
        val info = infoCelula(comPontos = true)
        assertEquals(0, info.saldoDiaMinutos)
        comporCelula(info)
        composeRule.onNodeWithText(info.saldoDiaFormatado, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText(info.horasTrabalhadasFormatadas, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("(+1h30)", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `descreverDia sem os parametros novos mantem a frase anterior`() {
        val info = infoCelula(comPontos = true, feriado = Feriado(nome = "X", tipo = TipoFeriado.ESTADUAL))
        val antes = descreverDia(diaCelula, info, hoje = false, pendente = false, mostrarConteudo = true)
        assertTrue("feriado X" in antes)
        assertTrue("banco" !in antes)
    }

    @Test
    fun `frase do leitor de tela diz o dia de ferias`() {
        val data = LocalDate.of(2026, 10, 20)
        val ferias = br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia(
            empregoId = 1L,
            tipo = br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2026, 10, 18),
            dataFim = LocalDate.of(2026, 11, 6)
        )
        val info = InfoDiaHistorico(ResumoDia(data = data), ausencias = listOf(ferias))
        val frase = descreverDia(data, info, hoje = false, pendente = false, mostrarConteudo = true, descreverTipoFeriado = true)
        assertTrue(frase, frase.contains("dia 3 de 20 de férias"))
    }

    private fun frase(info: InfoDiaHistorico, data: LocalDate) =
        descreverDia(data, info, hoje = false, pendente = false, mostrarConteudo = true, descreverTipoFeriado = true)

    private fun ausenciaFerias() = br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia(
        empregoId = 1L, tipo = br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2026, 10, 18), dataFim = LocalDate.of(2026, 11, 6)
    )

    @Test
    fun `frase de ferias nao duplica o tipo`() {
        val data = LocalDate.of(2026, 10, 20)
        val info = InfoDiaHistorico(ResumoDia(data = data), ausencias = listOf(ausenciaFerias()))
        assertEquals("terça-feira, 20 de outubro, dia 3 de 20 de férias", frase(info, data))
    }

    @Test
    fun `ferias so como ausencia principal tambem falam os dias`() {
        val data = LocalDate.of(2026, 10, 20)
        val info = InfoDiaHistorico(ResumoDia(data = data), ausencias = listOf(ausenciaFerias()))
        assertEquals(ausenciaFerias().tipo, info.ausenciaPrincipal?.tipo)
        assertTrue(frase(info, data).endsWith("dia 3 de 20 de férias"))
    }

    @Test
    fun `frase de feriado traz o nome`() {
        val data = LocalDate.of(2026, 4, 21)
        val info = InfoDiaHistorico(ResumoDia(data = data), feriado = Feriado(nome = "Tiradentes", tipo = TipoFeriado.NACIONAL))
        assertTrue(frase(info, data), frase(info, data).contains("feriado Tiradentes"))
    }

    @Test
    fun `frase de falta justificada traz o tipo`() {
        val data = LocalDate.of(2026, 10, 6)
        val falta = br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia(
            empregoId = 1L, tipo = br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia.Falta.Justificada, dataInicio = data
        )
        val info = InfoDiaHistorico(ResumoDia(data = data), ausencias = listOf(falta))
        assertTrue(frase(info, data), frase(info, data).contains(falta.tipo.descricao))
    }
}
