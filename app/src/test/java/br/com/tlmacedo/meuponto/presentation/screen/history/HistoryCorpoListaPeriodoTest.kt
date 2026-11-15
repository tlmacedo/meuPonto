package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Período do resumo na Lista (PR d): a barra lateral só aparece nos dias dentro do período
 * destacado (o mesmo do calendário); sem período, fora dele ou em feriado desativado, não há barra.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoryCorpoListaPeriodoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val periodo = PeriodoHistorico(LocalDate.of(2026, 10, 10), LocalDate.of(2026, 11, 9), 10)

    private fun dia(data: LocalDate) = InfoDiaHistorico(
        resumoCompleto = ResumoDiaCompleto(data = data, resumoDia = ResumoDia(data = data), pontos = emptyList())
    )

    private fun lista(periodoDestacado: PeriodoHistorico?, vararg datas: LocalDate) {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "light") {
                datas.forEach {
                    DiaListaComFeriado(
                        infoDia = dia(it),
                        onAbrirDia = {},
                        onAlternarFeriado = {},
                        periodoDestacado = periodoDestacado
                    )
                }
            }
        }
    }

    @Test
    fun `so os dias dentro do periodo tem a barra`() {
        // 2 dentro (uma ponta e o meio) e 2 fora (antes e depois).
        lista(periodo, LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 9), LocalDate.of(2026, 11, 10))
        composeRule.onAllNodesWithTag(TAG_BARRA_PERIODO_DIA, useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `periodo nulo nao mostra nenhuma barra`() {
        lista(null, LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 20))
        composeRule.onAllNodesWithTag(TAG_BARRA_PERIODO_DIA, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `feriado desativado nao tem barra`() {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "light") {
                FeriadoInativoItem(
                    feriado = Feriado(nome = "Tiradentes", tipo = TipoFeriado.NACIONAL, ativo = false),
                    onEditarFeriado = {},
                    onAlternarFeriado = {}
                )
            }
        }
        composeRule.onAllNodesWithTag(TAG_BARRA_PERIODO_DIA, useUnmergedTree = true).assertCountEquals(0)
    }
}
