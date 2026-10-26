package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import org.junit.Assert.assertEquals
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

    private var pedidas by mutableStateOf(0)
    private var recebidas by mutableStateOf(0)
    private var chamadasFiltro = 0

    /**
     * Lista cuja ponta (chave) nunca muda: filtro ativo em que os meses novos não trazem dia, ou os
     * dados ainda em voo. [pedidas] sobe no pedido; [recebidas] só quando o teste faz os dados chegarem.
     */
    private fun comporListaDeCargaLenta() {
        pedidas = 0
        recebidas = 0
        chamadasFiltro = 0
        composeRule.setContent {
            listState = rememberLazyListState()
            val dias = listOf(LocalDate.of(2026, 10, 5))
            EfeitosRolagemContinua(
                listState = listState,
                chaveMaisAntiga = dias.last().toString(),
                chaveMaisRecente = dias.first().toString(),
                maisAntigoNoTopo = false,
                carregando = pedidas != recebidas,
                onDefinirDiaVisivel = {},
                onCarregarMesAnterior = {
                    chamadasFiltro++
                    pedidas++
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
    }

    /** Com a carga em voo a rolagem pede no máximo 1 mês novo, por mais frames que passem. */
    @Test
    fun `lista nao encadeia pedidos enquanto a carga esta em voo`() {
        comporListaDeCargaLenta()

        composeRule.mainClock.advanceTimeBy(3000)
        composeRule.waitForIdle()

        assertEquals("pedidos com carga em voo: $chamadasFiltro", 1, chamadasFiltro)
    }

    /** Quando a carga chega sem dia novo na ponta, a rolagem continua, até o limite. */
    @Test
    fun `lista filtrada continua carregando quando a carga chega sem novidade ate o limite`() {
        comporListaDeCargaLenta()

        repeat(MAX_CARGAS_SEM_NOVIDADE + 5) {
            composeRule.runOnIdle { recebidas = pedidas }
            composeRule.mainClock.advanceTimeBy(500)
            composeRule.waitForIdle()
        }

        assertTrue("só $chamadasFiltro carga(s): parou cedo demais", chamadasFiltro > 3)
        assertTrue("cascata sem limite: $chamadasFiltro", chamadasFiltro <= MAX_CARGAS_SEM_NOVIDADE + 1)
    }

    /**
     * Ao bater o limite a ponta avisa [EfeitosRolagemContinua.onLimiteAtingido] (rodapé "Carregar
     * mais"); mudar a geração reinicia o contador e a rolagem volta a pedir meses (Task 11b).
     */
    @Test
    fun `limite atingido avisa e nova geracao reinicia o contador`() {
        pedidas = 0
        recebidas = 0
        chamadasFiltro = 0
        var geracao by mutableStateOf(0)
        var avisos = 0
        composeRule.setContent {
            listState = rememberLazyListState()
            val dias = listOf(LocalDate.of(2026, 10, 5))
            EfeitosRolagemContinua(
                listState = listState,
                chaveMaisAntiga = dias.last().toString(),
                chaveMaisRecente = dias.first().toString(),
                maisAntigoNoTopo = false,
                carregando = pedidas != recebidas,
                geracao = geracao,
                onLimiteAtingido = { avisos++ },
                onDefinirDiaVisivel = {},
                onCarregarMesAnterior = {
                    chamadasFiltro++
                    pedidas++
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
        fun chegarCargas(vezes: Int) = repeat(vezes) {
            composeRule.runOnIdle { recebidas = pedidas }
            composeRule.mainClock.advanceTimeBy(500)
            composeRule.waitForIdle()
        }

        chegarCargas(MAX_CARGAS_SEM_NOVIDADE + 5)
        val antesDaNovaGeracao = chamadasFiltro
        assertTrue("o limite não avisou a tela", avisos >= 1)

        composeRule.runOnIdle { geracao++ }
        chegarCargas(3)

        assertTrue("nova geração não voltou a carregar", chamadasFiltro > antesDaNovaGeracao)
    }

    /**
     * A área fixa acima da lista pode mudar de altura conforme o mês à vista (Task 11b, fix I1). Com
     * a tela parada, o dia informado não pode alternar entre dois meses: no máximo uma chamada e depois
     * estável. Aqui a área tem 0dp para outubro e 300dp para novembro, e a fronteira entre os blocos
     * fica a 160dp do topo da lista.
     */
    @Test
    fun `dia a vista nao oscila quando a area fixa muda de altura com o mes`() {
        var dia by mutableStateOf<LocalDate?>(null)
        var chamadas = 0
        val meses = listOf(base.minusMonths(1), base, base.plusMonths(1), base.plusMonths(2))
        composeRule.setContent {
            listState = rememberLazyListState()
            EfeitosRolagemContinua(
                listState = listState,
                chaveMaisAntiga = meses.first().toString(),
                chaveMaisRecente = meses.last().toString(),
                onDefinirDiaVisivel = {
                    chamadas++
                    dia = it
                },
                onCarregarMesAnterior = {},
                onCarregarProximoMes = {}
            )
            Column(Modifier.fillMaxSize()) {
                val alturaArea = if (dia?.let(YearMonth::from) == base.plusMonths(1)) 300.dp else 0.dp
                Box(Modifier.fillMaxWidth().height(alturaArea))
                LazyColumn(state = listState, modifier = Modifier.weight(1f).testTag("lista")) {
                    items(meses, key = { it.toString() }) { Box(Modifier.fillMaxWidth().height(400.dp)) }
                }
            }
        }
        composeRule.onNodeWithTag("lista").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        val deslocamento = with(composeRule.density) { 240.dp.roundToPx() }
        composeRule.runOnIdle { runBlocking { listState.scrollToItem(1, deslocamento) } }
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.waitForIdle()

        chamadas = 0
        composeRule.mainClock.advanceTimeBy(2000)
        composeRule.waitForIdle()

        assertTrue("o dia à vista oscilou: $chamadas chamadas com a tela parada", chamadas <= 1)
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
