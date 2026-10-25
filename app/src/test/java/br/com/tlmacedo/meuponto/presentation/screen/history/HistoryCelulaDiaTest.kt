package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.presentation.components.CalendarView
import br.com.tlmacedo.meuponto.presentation.components.descreverDia
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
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
}
