package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.itensCalendarioAusencias
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

/** Legenda do calendário: o Histórico lista Hoje, Pendência, Ausência e Falta/feriado; o período não é mais legendado (sem colchete) e Ausências tem legenda própria. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoryCalendarioLegendaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val umMes = JanelaMeses(YearMonth.of(2026, 10), YearMonth.of(2026, 10))

    /** Mostra os itens numa lista e rola até o último (a legenda), que o LazyColumn só compõe quando visível. */
    private fun mostrarERolarAteOFim(ultimoItem: Int, itens: LazyListScope.() -> Unit) {
        lateinit var estado: LazyListState
        composeRule.setContent {
            MeuPontoTheme {
                estado = rememberLazyListState()
                LazyColumn(state = estado, content = itens)
            }
        }
        composeRule.runOnUiThread { runBlocking { estado.scrollToItem(ultimoItem) } }
        composeRule.waitForIdle()
    }

    @Test
    fun `legenda do Historico nao traz mais o Periodo (sem colchete no calendario)`() {
        val uiState = HistoryUiState(
            janelaPedida = umMes, diaInicioFechamento = 11, diaVisivel = LocalDate.of(2026, 10, 25)
        )
        mostrarERolarAteOFim(ultimoItem = 1) {
            itensCalendarioContinuo(uiState, emptyMap(), emptySet(), 1f) {}
        }

        composeRule.onAllNodesWithText("Mês de RH").assertCountEquals(0)
        composeRule.onAllNodesWithText("Hoje").assertCountEquals(1)
        composeRule.onAllNodesWithText("Pendência").assertCountEquals(1)
    }

    @Test
    fun `legenda de Ausencias nao inclui Periodo`() {
        mostrarERolarAteOFim(ultimoItem = 1) {
            itensCalendarioAusencias(listOf(YearMonth.of(2026, 10)), emptyList()) {}
        }

        composeRule.onAllNodesWithText("Mês de RH").assertCountEquals(0)
        composeRule.onAllNodesWithText("Ciclo do banco").assertCountEquals(0)
        composeRule.onAllNodesWithText("Feriado").assertCountEquals(1)
    }
}
