package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.DiaComHoraExtra
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime

/**
 * Capturas da tela Horas Extras no padrão das telas refeitas (seletor segmentado, cartão de resumo neutro,
 * campos da família, dias em cartão neutro), 360dp, escuro, claro e fonte 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/horasextras/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1000dp-xxhdpi")
class HorasExtrasCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val umDia = listOf(
        DiaComHoraExtra(
            data = LocalDate.of(2026, 12, 11),
            saldoMinutos = 21,
            justificativa = "task g586b aro",
            horarios = listOf("09:01", "12:38", "13:50", "18:34").map { LocalTime.parse(it) }
        )
    )

    private val tresDias = umDia + listOf(
        DiaComHoraExtra(
            data = LocalDate.of(2026, 12, 14),
            saldoMinutos = 95,
            justificativa = "",
            horarios = listOf("08:00", "12:00", "13:00", "19:35").map { LocalTime.parse(it) }
        ),
        DiaComHoraExtra(
            data = LocalDate.of(2026, 12, 15),
            saldoMinutos = 45,
            justificativa = "Fechamento do mês com o time",
            horarios = listOf("08:10", "12:05", "13:05", "18:50").map { LocalTime.parse(it) }
        )
    )

    private fun estado(dias: List<DiaComHoraExtra>, ciclo: Boolean = true) = HorasExtrasUiState(
        dataInicio = LocalDate.of(2026, 12, 11),
        dataFim = LocalDate.of(2027, 1, 10),
        dias = dias,
        periodoSelecionado = PeriodoHorasExtras.MES_RH,
        cicloBancoDisponivel = ciclo,
        empregoNome = "Sidia Instituto de Ciência e Tecnologia",
        hoje = LocalDate.of(2026, 12, 20)
    )

    private fun gravar(nome: String, fonte: Float, tema: String, ui: HorasExtrasUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                HorasExtrasContent(
                    uiState = ui,
                    snackbarHostState = SnackbarHostState(),
                    onNavigateBack = {},
                    onAction = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/horasextras/$nome.png")
    }

    @Test fun escuro() = gravar("escuro", 1f, "dark", estado(umDia))

    @Test fun claro() = gravar("claro", 1f, "light", estado(tresDias))

    @Config(qualifiers = "pt-rBR-w360dp-h1500dp-xxhdpi")
    @Test fun escuro_fonte2x() = gravar("escuro_fonte2x", 2f, "dark", estado(tresDias))

    @Config(qualifiers = "pt-rBR-w360dp-h1500dp-xxhdpi")
    @Test fun claro_fonte2x() = gravar("claro_fonte2x", 2f, "light", estado(umDia, ciclo = false))

    @Test fun rotulos_do_periodo() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inicio = LocalDate.of(2026, 12, 11)
        val fim = LocalDate.of(2027, 1, 10)
        assertEquals("Dezembro de 2026", tituloDoPeriodo(context, PeriodoHorasExtras.MES_RH, inicio))
        assertEquals("11/12 a 10/01", intervaloDoPeriodo(context, PeriodoHorasExtras.MES_RH, inicio, fim))
        assertEquals("11/12/26 a 10/01/27", intervaloDoPeriodo(context, PeriodoHorasExtras.CICLO_BANCO, inicio, fim))
        assertEquals("SEX", diaSemanaAbreviado(inicio))
    }
}
