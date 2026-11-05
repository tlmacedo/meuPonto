package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.components.CalendarView
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/** CalendarView repassa o banco acumulado à célula do Histórico; sem os parâmetros (Ausências) nada aparece. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoryCalendarioBancoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val dia = LocalDate.of(2026, 10, 20)

    private val info = InfoDiaHistorico(
        resumoCompleto = ResumoDiaCompleto(
            data = dia,
            resumoDia = ResumoDia(data = dia),
            pontos = listOf(Ponto(empregoId = 1L, dataHora = LocalDateTime.of(dia, LocalTime.of(8, 0)), horaConsiderada = LocalTime.of(8, 0)))
        )
    )

    private fun compor(parametros: Boolean, habilitado: Boolean = true) {
        composeRule.setContent {
            MeuPontoTheme {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    if (parametros) {
                        CalendarView(
                            yearMonth = YearMonth.of(2026, 10),
                            diasHistorico = listOf(info),
                            bancoHabilitado = habilitado,
                            bancoAcumuladoDe = { 90 },
                            // Célula larga: a ausência do banco nos testes negativos não vem de falta de espaço.
                            proporcaoCelula = 1.25f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        CalendarView(
                            yearMonth = YearMonth.of(2026, 10),
                            diasHistorico = listOf(info),
                            // Célula larga: a ausência do banco nos testes negativos não vem de falta de espaço.
                            proporcaoCelula = 1.25f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `banco habilitado mostra o acumulado do dia com pontos`() {
        compor(parametros = true)
        composeRule.onNodeWithText("(+1h30)", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `banco desabilitado nao mostra o acumulado`() {
        compor(parametros = true, habilitado = false)
        composeRule.onNodeWithText("(+1h30)", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `sem os parametros do banco (Ausencias) nao mostra o acumulado`() {
        compor(parametros = false)
        composeRule.onNodeWithText("(+1h30)", useUnmergedTree = true).assertDoesNotExist()
    }
}
