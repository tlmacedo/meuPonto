package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Emprego
import io.mockk.every
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

/**
 * Falha ao ampliar a janela (review do PR #100, item A): a janela volta à última com dados, a
 * rolagem não pede mais nada sozinha e "Tentar de novo" recarrega.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelFalhaJanelaTest {

    private val h = HistoryVmHarness()
    private val inicioInicial: LocalDate = h.mesAtual.minusMonths(2).atDay(1)

    /** Pedidos ao banco de janelas que começam antes da janela inicial (as ampliações para trás). */
    private var pedidosAmpliados = 0
    private var ampliacaoFalha = true

    @Before
    fun setUp() {
        h.preparar()
        every { h.pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } answers {
            val inicio = secondArg<LocalDate>()
            if (inicio < inicioInicial) {
                pedidosAmpliados++
                if (ampliacaoFalha) flow { throw IOException("falha de leitura") } else flowOf(emptyList())
            } else {
                flowOf(emptyList())
            }
        }
    }

    @After
    fun tearDown() = h.encerrar()

    @Test
    fun `falha ao pedir o mes anterior devolve a janela a ultima valida e mantem o erro`() {
        val viewModel = h.criarViewModel()

        viewModel.carregarMesAnterior()
        h.avancar()

        val estado = viewModel.uiState.value
        assertEquals(h.mesAtual.minusMonths(2), estado.janelaPedida.maisAntigo)
        assertEquals(h.mesAtual.minusMonths(2), estado.janelaRecebida.maisAntigo)
        assertEquals(h.mesAtual, estado.janelaPedida.maisRecente)
        assertFalse(estado.carregandoJanela)
        assertNotNull(estado.erroCarga)
    }

    @Test
    fun `depois da falha a rolagem nao faz novos pedidos automaticos`() {
        val viewModel = h.criarViewModel()
        viewModel.carregarMesAnterior()
        h.avancar()
        assertEquals(1, pedidosAmpliados)

        repeat(5) {
            viewModel.carregarMesAnterior()
            viewModel.carregarProximoMes()
            h.avancar()
        }

        assertEquals(1, pedidosAmpliados)
        assertEquals(h.mesAtual, viewModel.uiState.value.janelaPedida.maisRecente)
    }

    @Test
    fun `tentar de novo recarrega a janela e libera a rolagem`() {
        val viewModel = h.criarViewModel()
        viewModel.carregarMesAnterior()
        h.avancar()
        ampliacaoFalha = false

        viewModel.tentarDeNovo()
        h.avancar()
        assertNull(viewModel.uiState.value.erroCarga)

        viewModel.carregarMesAnterior()
        h.avancar()
        assertEquals(2, pedidosAmpliados)
        assertEquals(h.mesAtual.minusMonths(3), viewModel.uiState.value.janelaPedida.maisAntigo)
        assertNull(viewModel.uiState.value.erroCarga)
    }

    @Test
    fun `carregar mais do filtro e acao do usuario e libera o pedido`() {
        val viewModel = h.criarViewModel()
        viewModel.carregarMesAnterior()
        h.avancar()
        ampliacaoFalha = false

        viewModel.carregarMaisComFiltro()
        h.avancar()

        assertEquals(2, pedidosAmpliados)
        assertEquals(h.mesAtual.minusMonths(3), viewModel.uiState.value.janelaPedida.maisAntigo)
    }

    @Test
    fun `sem erro o comportamento anterior continua`() {
        ampliacaoFalha = false
        val viewModel = h.criarViewModel()

        viewModel.carregarMesAnterior()
        viewModel.carregarProximoMes()
        h.avancar()

        val estado = viewModel.uiState.value
        assertEquals(h.mesAtual.minusMonths(3), estado.janelaPedida.maisAntigo)
        assertEquals(h.mesAtual.plusMonths(1), estado.janelaPedida.maisRecente)
        assertNull(estado.erroCarga)
    }

    @Test
    fun `salto com falha de carga volta ao dia anterior e nao pede rolagem`() {
        val viewModel = h.criarViewModel()
        val diaAntes = viewModel.uiState.value.diaVisivel
        val eventos = coletarEventos(viewModel)

        viewModel.irParaMes(h.mesAtual.minusMonths(6).year, h.mesAtual.minusMonths(6).monthValue)
        h.avancar()

        val estado = viewModel.uiState.value
        assertEquals(diaAntes, estado.diaVisivel)
        assertNotNull(estado.erroCarga)
        assertFalse(estado.carregandoJanela)
        assertEquals(emptyList<HistoryUiEvent.RolarParaData>(), eventos.filterIsInstance<HistoryUiEvent.RolarParaData>())
    }

    @Test
    fun `salto com sucesso rola uma vez e so depois da chegada dos dados`() {
        val viewModel = h.criarViewModel()
        val comporta = CompletableDeferred<Unit>()
        every { h.pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } answers {
            if (secondArg<LocalDate>() < inicioInicial) flow { comporta.await(); emit(emptyList()) } else flowOf(emptyList())
        }
        val eventos = coletarEventos(viewModel)

        viewModel.irParaMes(h.mesAtual.minusMonths(6).year, h.mesAtual.minusMonths(6).monthValue)
        // O coletor roda de verdade (runCurrent) e a carga está presa: nada de rolagem ainda.
        h.dispatcher.scheduler.runCurrent()
        assertEquals(0, eventos.filterIsInstance<HistoryUiEvent.RolarParaData>().size)

        comporta.complete(Unit)
        h.avancar()

        assertEquals(1, eventos.filterIsInstance<HistoryUiEvent.RolarParaData>().size)
    }

    @Test
    fun `tentar de novo com carga em voo mantem os pedidos automaticos pausados`() {
        val viewModel = h.criarViewModel()
        viewModel.carregarMesAnterior()
        h.avancar()
        assertNotNull(viewModel.uiState.value.erroCarga)
        val comporta = CompletableDeferred<Unit>()
        every { h.pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns
            flow { comporta.await(); emit(emptyList()) }

        viewModel.tentarDeNovo()
        h.avancar()
        val janelaAntes = viewModel.uiState.value.janelaPedida
        viewModel.carregarMesAnterior()
        h.avancar()

        assertTrue(viewModel.uiState.value.pedidosAutomaticosPausados)
        assertEquals(janelaAntes, viewModel.uiState.value.janelaPedida)
        comporta.complete(Unit)
        h.avancar()
        assertNull(viewModel.uiState.value.erroCarga)
    }

    // ---- Saltos pendentes (review final da limpeza B) ----

    private fun rolagens(eventos: List<HistoryUiEvent>) = eventos.filterIsInstance<HistoryUiEvent.RolarParaData>()

    private fun mesLonge(meses: Long) = h.mesAtual.minusMonths(meses)

    /** Carga das janelas ampliadas presa em [comporta]; a janela inicial segue normal. */
    private fun prenderAmpliacoes(comporta: CompletableDeferred<Unit>) {
        every { h.pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } answers {
            if (secondArg<LocalDate>() < inicioInicial) flow { comporta.await(); emit(emptyList()) } else flowOf(emptyList())
        }
    }

    @Test
    fun `salto sem emprego e descartado e nao reverte o dia visivel numa falha posterior`() {
        val ativo = MutableStateFlow<Emprego?>(null)
        every { h.obterEmpregoAtivoUseCase.observar() } returns ativo
        val viewModel = h.criarViewModel()
        val eventos = coletarEventos(viewModel)
        viewModel.definirDiaVisivel(h.hoje.minusDays(10))
        h.avancar()

        viewModel.irParaMes(mesLonge(6).year, mesLonge(6).monthValue)
        h.avancar()
        ativo.value = h.emprego()
        h.avancar()
        val diaAntesDaFalha = viewModel.uiState.value.diaVisivel
        // Com o emprego já lido, uma falha qualquer de ampliação não pode reviver o salto antigo.
        viewModel.carregarMesAnterior()
        h.avancar()

        assertNotNull(viewModel.uiState.value.erroCarga)
        assertEquals(diaAntesDaFalha, viewModel.uiState.value.diaVisivel)
        assertEquals(emptyList<HistoryUiEvent.RolarParaData>(), rolagens(eventos))
    }

    @Test
    fun `salto pendente e descartado quando o emprego ativo some`() {
        val ativo = MutableStateFlow<Emprego?>(h.emprego())
        every { h.obterEmpregoAtivoUseCase.observar() } returns ativo
        val comporta = CompletableDeferred<Unit>()
        prenderAmpliacoes(comporta)
        val viewModel = h.criarViewModel()
        val eventos = coletarEventos(viewModel)
        viewModel.irParaMes(mesLonge(6).year, mesLonge(6).monthValue)
        h.dispatcher.scheduler.runCurrent()

        ativo.value = null
        h.dispatcher.scheduler.runCurrent()
        ativo.value = h.emprego()
        comporta.complete(Unit)
        h.avancar()

        assertEquals(emptyList<HistoryUiEvent.RolarParaData>(), rolagens(eventos))
    }

    @Test
    fun `salto do emprego A nao rola nem reverte o dia visivel no emprego B`() {
        val viewModel = h.criarViewModel()
        val eventos = coletarEventos(viewModel)
        viewModel.definirDiaVisivel(h.hoje.minusDays(10))
        h.avancar()
        val comporta = CompletableDeferred<Unit>()
        prenderAmpliacoes(comporta)
        viewModel.irParaMes(mesLonge(6).year, mesLonge(6).monthValue)
        h.dispatcher.scheduler.runCurrent()

        h.empregoAtivo.value = h.emprego(2L, "B")
        comporta.complete(Unit)
        h.avancar()

        assertEquals(emptyList<HistoryUiEvent.RolarParaData>(), rolagens(eventos))
        assertEquals(h.hoje, viewModel.uiState.value.diaVisivel)
    }

    @Test
    fun `falha da carga de B nao devolve o dia visivel anterior do salto de A`() {
        val viewModel = h.criarViewModel()
        viewModel.definirDiaVisivel(h.hoje.minusDays(10))
        h.avancar()
        prenderAmpliacoes(CompletableDeferred())
        viewModel.irParaMes(mesLonge(6).year, mesLonge(6).monthValue)
        h.dispatcher.scheduler.runCurrent()
        every { h.pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns
            flow { throw IOException("falha de B") }

        h.empregoAtivo.value = h.emprego(2L, "B")
        h.avancar()

        assertNotNull(viewModel.uiState.value.erroCarga)
        assertEquals(h.hoje, viewModel.uiState.value.diaVisivel)
    }

    @Test
    fun `dois saltos seguidos em falha voltam ao dia original do primeiro`() {
        val viewModel = h.criarViewModel()
        viewModel.definirDiaVisivel(h.hoje.minusDays(10))
        h.avancar()
        val original = viewModel.uiState.value.diaVisivel
        val eventos = coletarEventos(viewModel)

        // Os dois saltos acontecem antes de a primeira carga falhar.
        viewModel.irParaMes(mesLonge(6).year, mesLonge(6).monthValue)
        viewModel.irParaMes(mesLonge(8).year, mesLonge(8).monthValue)
        h.avancar()

        assertNotNull(viewModel.uiState.value.erroCarga)
        assertEquals(original, viewModel.uiState.value.diaVisivel)
        assertEquals(emptyList<HistoryUiEvent.RolarParaData>(), rolagens(eventos))
    }

    @Test
    fun `segundo salto dentro da janela recebida rola na hora sem nova carga`() {
        val viewModel = h.criarViewModel()
        val eventos = coletarEventos(viewModel)
        val comporta = CompletableDeferred<Unit>()
        prenderAmpliacoes(comporta)
        viewModel.irParaMes(mesLonge(6).year, mesLonge(6).monthValue)
        h.dispatcher.scheduler.runCurrent()
        assertEquals(0, rolagens(eventos).size)
        // Só conta pedidos de janela (antes da inicial); o resumo do mês de RH tem a própria consulta.
        var chamadas = 0
        every { h.pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } answers {
            if (secondArg<LocalDate>() <= inicioInicial) chamadas++
            flowOf(emptyList())
        }

        viewModel.irParaMes(h.mesAtual.minusMonths(1).year, h.mesAtual.minusMonths(1).monthValue)
        h.dispatcher.scheduler.runCurrent()

        assertEquals(0, chamadas)
        assertEquals(1, rolagens(eventos).size)
        assertEquals(h.mesAtual.minusMonths(1), java.time.YearMonth.from(rolagens(eventos).single().data))
        comporta.complete(Unit)
        h.avancar()
        assertEquals(1, rolagens(eventos).size)
    }

    @Test
    fun `salto em falha seguido de tentar de novo nao renasce e mantem o dia revertido`() {
        val viewModel = h.criarViewModel()
        viewModel.definirDiaVisivel(h.hoje.minusDays(10))
        h.avancar()
        val original = viewModel.uiState.value.diaVisivel
        val eventos = coletarEventos(viewModel)
        viewModel.irParaMes(mesLonge(6).year, mesLonge(6).monthValue)
        h.avancar()
        assertNotNull(viewModel.uiState.value.erroCarga)
        assertEquals(original, viewModel.uiState.value.diaVisivel)
        ampliacaoFalha = false

        viewModel.tentarDeNovo()
        h.avancar()

        assertNull(viewModel.uiState.value.erroCarga)
        assertEquals(original, viewModel.uiState.value.diaVisivel)
        assertEquals(emptyList<HistoryUiEvent.RolarParaData>(), rolagens(eventos))
    }

    private fun coletarEventos(viewModel: HistoryViewModel): MutableList<HistoryUiEvent> {
        val eventos = mutableListOf<HistoryUiEvent>()
        CoroutineScope(h.dispatcher).launch { viewModel.uiEvent.collect { eventos += it } }
        h.avancar()
        return eventos
    }
}
