package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

/**
 * Garante que a rolagem até as pontas de cima não dispara cargas em cascata, mesmo com itens sem
 * chave (resumo e filtros) antes dos dados, como no Histórico.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoryRolagemContinuaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val base = YearMonth.of(2026, 10)
    private val teto = 24
    private lateinit var listState: androidx.compose.foundation.lazy.LazyListState

    @Test
    fun `calendario no topo carrega poucos meses anteriores e nao em cascata`() {
        var antigo by mutableStateOf(base.minusMonths(2))
        var chamadas = 0
        composeRule.setContent {
            listState = rememberLazyListState()
            EfeitosRolagemContinua(
                listState = listState,
                chaveMaisAntiga = antigo.toString(),
                chaveMaisRecente = base.toString(),
                onDefinirDiaVisivel = {},
                onCarregarMesAnterior = {
                    chamadas++
                    if (chamadas <= teto) antigo = antigo.minusMonths(1)
                },
                onCarregarProximoMes = {}
            )
            LazyColumn(state = listState, modifier = Modifier.testTag("lista")) {
                item { Box(Modifier.fillMaxWidth().height(200.dp).background(Color.Gray)) }
                item { Box(Modifier.fillMaxWidth().height(200.dp).background(Color.LightGray)) }
                val meses = generateSequence(antigo) { it.plusMonths(1) }.takeWhile { it <= base }.toList()
                items(meses, key = { it.toString() }) { Box(Modifier.fillMaxWidth().height(400.dp)) }
            }
        }

        verificarSemCascata(chamadasAtuais = { chamadas })
    }

    @Test
    fun `lista no topo carrega poucos meses futuros e nao em cascata`() {
        var recente by mutableStateOf(base)
        var chamadas = 0
        composeRule.setContent {
            listState = rememberLazyListState()
            val dias = generateSequence(recente.atEndOfMonth()) { it.minusDays(1) }
                .takeWhile { !it.isBefore(base.minusMonths(1).atDay(1)) }
                .toList()
            EfeitosRolagemContinua(
                listState = listState,
                chaveMaisAntiga = dias.last().toString(),
                chaveMaisRecente = dias.first().toString(),
                maisAntigoNoTopo = false,
                onDefinirDiaVisivel = {},
                onCarregarMesAnterior = {},
                onCarregarProximoMes = {
                    chamadas++
                    if (chamadas <= teto) recente = recente.plusMonths(1)
                }
            )
            LazyColumn(state = listState, modifier = Modifier.testTag("lista")) {
                item { Box(Modifier.fillMaxWidth().height(200.dp).background(Color.Gray)) }
                item { Box(Modifier.fillMaxWidth().height(200.dp).background(Color.LightGray)) }
                items(dias, key = { it.toString() }) { dia: LocalDate ->
                    Box(Modifier.fillMaxWidth().height(120.dp))
                }
            }
        }

        verificarSemCascata(chamadasAtuais = { chamadas })
    }

    /**
     * Lista com filtro ativo: os meses novos não trazem nenhum dia que passe no filtro, então as
     * chaves das pontas da lista não mudam. A carga por rolagem não pode parar no primeiro mês
     * vazio (Minor da Task 6), mas também não pode encadear sem fim.
     */
    @Test
    fun `lista filtrada continua carregando quando o mes novo nao traz dia que passe no filtro`() {
        var janela by mutableStateOf(0)
        var chamadas = 0
        composeRule.setContent {
            listState = rememberLazyListState()
            val dias = listOf(LocalDate.of(2026, 10, 5))
            EfeitosRolagemContinua(
                listState = listState,
                chaveMaisAntiga = dias.last().toString(),
                chaveMaisRecente = dias.first().toString(),
                maisAntigoNoTopo = false,
                janelaCarregada = janela,
                onDefinirDiaVisivel = {},
                onCarregarMesAnterior = {
                    chamadas++
                    janela++
                },
                onCarregarProximoMes = {}
            )
            LazyColumn(state = listState, modifier = Modifier.testTag("lista")) {
                item { Box(Modifier.fillMaxWidth().height(1200.dp).background(Color.Gray)) }
                items(dias, key = { it.toString() }) { Box(Modifier.fillMaxWidth().height(120.dp)) }
            }
        }

        composeRule.onNodeWithTag("lista").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(2000)
        composeRule.waitForIdle()

        assertTrue("só $chamadas carga(s): parou no primeiro mês vazio", chamadas > 1)
        assertTrue("cascata sem limite: $chamadas cargas", chamadas <= MAX_CARGAS_SEM_NOVIDADE + 1)
    }

    /**
     * Um gesto real marca que o usuário rolou. Ao voltar ao topo (resumo e filtros sem chave à vista,
     * a ponta de cima logo abaixo deles), nada deve ser carregado: a ponta só dispara quando é o
     * primeiro item visível. Antes da correção isso encadeava cargas até o teto do teste.
     */
    private fun verificarSemCascata(chamadasAtuais: () -> Int) {
        composeRule.onNodeWithTag("lista").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        val antes = chamadasAtuais()
        composeRule.runOnIdle { runBlocking { listState.scrollToItem(0) } }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(2000)
        composeRule.waitForIdle()
        assertTrue("cascata no topo: ${chamadasAtuais() - antes} cargas", chamadasAtuais() == antes)
    }
}
