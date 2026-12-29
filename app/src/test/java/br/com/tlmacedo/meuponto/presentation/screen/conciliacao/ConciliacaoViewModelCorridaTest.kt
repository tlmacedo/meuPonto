package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.CalcularDivergenciaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ConciliarExcedenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaParaConciliar
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeContextoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ListarDiasParaConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.RegistrarExtratoOficialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ReverterConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Corridas entre operações antigas e a troca de dia/mês. Usa dispatcher PADRÃO (não Unconfined), para
 * que as corrotinas só andem em advanceUntilIdle e dê para interromper uma operação no meio.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ConciliacaoViewModelCorridaTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val fuso = ZoneId.of("America/Boa_Vista")
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao(banco = 331)
    private val obterEmprego = mockk<ObterEmpregoAtivoUseCase>()
    private val emprego = mockk<Emprego>(relaxed = true) { every { id } returns 1L }

    private fun d(dia: Int, mes: Int = 10) = LocalDate.of(2026, mes, dia)

    @Before
    fun setup() {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)
        ctx.dia(d(16), saldoDiaMinutos = 100, retidoMinutos = 0)
    }

    private fun criar(
        listar: ListarDiasParaConciliacaoUseCase =
            ListarDiasParaConciliacaoUseCase(repo, CalcularDivergenciaDiaUseCase(repo, ctx), mainDispatcherRule.testDispatcher)
    ) = ConciliacaoViewModel(
        contextoDeTeste(), resolvedorDeTeste(contextoDeTeste()), obterEmprego, listar, repo, RegistrarExtratoOficialUseCase(repo),
        CalcularDivergenciaDiaUseCase(repo, ctx), ConciliarExcedenteUseCase(repo, ctx),
        ReverterConciliacaoUseCase(repo), simuladorDeTeste(), Clock.fixed(d(20).atStartOfDay(fuso).toInstant(), fuso)
    )

    private fun ConciliacaoViewModel.evento(codigo: String, credito: String) =
        onAction(ConciliacaoAction.AdicionarEvento(EventoExtratoForm(codigo = codigo, descricao = "Evento $codigo", credito = credito)))

    /** Abre 15/10 com extrato de 216 min, uma decisão e a prévia pronta para aplicar. */
    private fun TestScopeAvanco.prepararAplicacao(vm: ConciliacaoViewModel) {
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        avancar()
        vm.evento("1", "03:36")
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        avancar()
        vm.onAction(ConciliacaoAction.AdicionarDecisao(DecisaoForm(minutos = "01:48", justificativa = "Folha")))
        vm.onAction(ConciliacaoAction.GerarPrevia)
        avancar()
        assertTrue(vm.uiState.value.podeAplicar)
    }

    /** Coleta os eventos (snackbar) desde já; o coletor sem replay precisa estar inscrito antes da emissão. */
    private fun TestScope.coletarEventos(vm: ConciliacaoViewModel): MutableList<ConciliacaoEvent> {
        val lista = mutableListOf<ConciliacaoEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.eventos.toList(lista) }
        return lista
    }

    private fun msg(texto: String) = ConciliacaoEvent.MostrarMensagem(texto)

    private class TestScopeAvanco(val avancar: () -> Unit) {
        operator fun invoke() = avancar()
    }

    @Test
    fun `aplicar do dia A em andamento nao toca o estado do dia B nem vaza evento`() = runTest {
        val avanco = TestScopeAvanco { advanceUntilIdle() }
        val vm = criar(); advanceUntilIdle()
        val eventos = coletarEventos(vm)
        with(avanco) { prepararAplicacao(vm) }
        repo.portaoAplicar = CompletableDeferred()

        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle() // aplicar preso no portão, ocupado
        assertTrue(vm.uiState.value.ocupado)

        vm.onAction(ConciliacaoAction.AbrirDia(d(16)))
        advanceUntilIdle()
        vm.evento("7", "01:00")
        vm.onAction(ConciliacaoAction.AdicionarDecisao(DecisaoForm(minutos = "00:10", justificativa = "B")))
        assertFalse(vm.uiState.value.ocupado)

        repo.portaoAplicar!!.complete(Unit) // a gravação de A termina agora
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(d(16), s.diaSelecionado)
        assertFalse(s.ocupado)
        assertEquals(1, s.eventosForm.size)
        assertEquals(1, s.decisoesForm.size)
        assertNull(s.mensagemErro)
        assertTrue(s.movimentos.isEmpty())
        // A gravação de A foi concluída no banco, mas o aviso dela não aparece diante do dia B.
        assertEquals(1, repo.movimentos.size)
        assertEquals(d(15), repo.movimentos.single().dataReferencia)
        assertTrue("evento vazou para o dia B: $eventos", eventos.none { it == ConciliacaoEvent.MostrarMensagem("Conciliação aplicada.") })
    }

    @Test
    fun `clique duplo em Aplicar dispara uma unica gravacao`() = runTest {
        val avanco = TestScopeAvanco { advanceUntilIdle() }
        val vm = criar(); advanceUntilIdle()
        with(avanco) { prepararAplicacao(vm) }
        repo.portaoAplicar = CompletableDeferred()
        val antes = repo.chamadasAplicar

        vm.onAction(ConciliacaoAction.Aplicar)
        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()
        repo.portaoAplicar!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repo.chamadasAplicar - antes)
        assertEquals(1, repo.movimentos.size)
        assertFalse(vm.uiState.value.ocupado)
    }

    @Test
    fun `trocar de mes durante o carregamento descarta o resultado antigo`() = runTest {
        val portao = CompletableDeferred<Unit>()
        val diaOutubro = DiaParaConciliar(d(15), 213, 108, null, null, false, false)
        val diaSetembro = DiaParaConciliar(d(9, 9), 10, 0, null, null, false, false)
        val listar = mockk<ListarDiasParaConciliacaoUseCase>()
        coEvery { listar(1L, any(), any()) } coAnswers {
            if (secondArg<LocalDate>().month.value == 10) {
                withContext(NonCancellable) { portao.await() }
                Result.success(listOf(diaOutubro))
            } else {
                Result.success(listOf(diaSetembro))
            }
        }
        val vm = criar(listar)
        advanceUntilIdle() // outubro preso no portão
        assertTrue(vm.uiState.value.carregandoLista)

        vm.onAction(ConciliacaoAction.MesAnterior)
        advanceUntilIdle()
        assertEquals(listOf(diaSetembro), vm.uiState.value.dias)

        portao.complete(Unit) // a consulta velha de outubro termina depois
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(YearMonth.of(2026, 9), s.mes)
        assertEquals(listOf(diaSetembro), s.dias)
        assertFalse(s.carregandoLista)
    }

    @Test
    fun `gerar previa e registrar durante a carga do dia nao travam carregandoDia nem deixam divergencia nula sem erro`() = runTest {
        val vm = criar(); advanceUntilIdle()
        repo.portaoLeituraExtrato = CompletableDeferred()

        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle() // carga presa na leitura do extrato
        assertTrue(vm.uiState.value.carregandoDia)
        vm.evento("1", "03:36")
        vm.onAction(ConciliacaoAction.AdicionarDecisao(DecisaoForm(minutos = "01:48", justificativa = "Folha")))
        vm.onAction(ConciliacaoAction.GerarPrevia)
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        advanceUntilIdle()
        assertTrue("a carga continua em andamento", vm.uiState.value.carregandoDia)
        assertFalse("ações dependentes do dia esperam a carga", vm.uiState.value.ocupado)

        repo.portaoLeituraExtrato!!.complete(Unit)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertFalse(s.carregandoDia)
        assertTrue("divergência ou erro", s.divergencia != null || s.erroDivergencia != null)
        assertNotNull(s.divergencia)
        assertNull(s.previa)
        assertEquals(0, repo.extrato.size)
    }

    @Test
    fun `falha ao reler o dia depois de gravar zera a divergencia e mostra erro`() = runTest {
        val vm = criar(); advanceUntilIdle()
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()
        vm.evento("1", "03:36")
        repo.falharLeituraMovimentos = true // a releitura depois da gravação vai falhar
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(1, repo.extrato.size) // gravou
        assertFalse(s.carregandoDia)
        assertFalse(s.ocupado)
        assertNull(s.divergencia)
        assertTrue(s.extratoRegistrado.isEmpty())
        assertTrue(s.erroDivergencia!!.contains("gravação foi feita"))
    }

    @Test
    fun `voltar para a lista durante a gravacao e recusado`() = runTest {
        val avanco = TestScopeAvanco { advanceUntilIdle() }
        val vm = criar(); advanceUntilIdle()
        with(avanco) { prepararAplicacao(vm) }
        repo.portaoAplicar = CompletableDeferred()
        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.ocupado)

        vm.onAction(ConciliacaoAction.VoltarParaLista)
        advanceUntilIdle()
        assertEquals(d(15), vm.uiState.value.diaSelecionado)

        repo.portaoAplicar!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.ocupado)
        vm.onAction(ConciliacaoAction.VoltarParaLista)
        assertNull(vm.uiState.value.diaSelecionado)
    }

    // ------------------------------------------------------------------ prévia velha (a)

    @Test
    fun `editar a decisao enquanto a previa calcula nao publica a previa velha`() = runTest {
        val vm = criar(); advanceUntilIdle()
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()
        vm.onAction(ConciliacaoAction.AdicionarDecisao(DecisaoForm(minutos = "01:48", justificativa = "Folha")))
        ctx.portaoBanco = CompletableDeferred() // a prévia fica presa no cálculo do banco

        vm.onAction(ConciliacaoAction.GerarPrevia)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.ocupado)

        val linha = vm.uiState.value.decisoesForm.single()
        vm.onAction(ConciliacaoAction.EditarDecisao(linha.copy(minutos = "01:00"))) // editou durante o cálculo
        ctx.portaoBanco!!.complete(Unit)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertFalse(s.ocupado)
        assertNull("a prévia calculada para a decisão antiga não pode aparecer", s.previa)
        assertFalse(s.podeAplicar)
        assertEquals("01:00", s.decisoesForm.single().minutos)
    }

    // ------------------------------------------------------------------ carga com portão não cancelável (b)

    @Test
    fun `carga lenta do dia A que ignora o cancelamento nao toca o dia B`() = runTest {
        val vm = criar(); advanceUntilIdle() // lista carregada antes de armar o portão
        repo.portoesExtratoPorData[d(15)] = CompletableDeferred()

        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle() // A presa na leitura do extrato
        assertTrue(vm.uiState.value.carregandoDia)

        vm.onAction(ConciliacaoAction.AbrirDia(d(16)))
        advanceUntilIdle()
        vm.evento("7", "01:00")
        assertFalse(vm.uiState.value.carregandoDia)
        assertEquals(d(16), vm.uiState.value.divergencia!!.data)

        repo.portoesExtratoPorData[d(15)]!!.complete(Unit) // a carga velha de A termina agora
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(d(16), s.diaSelecionado)
        assertFalse(s.carregandoDia)
        assertEquals(d(16), s.divergencia!!.data)
        assertNull(s.erroDivergencia)
        assertEquals(1, s.eventosForm.size)
    }

    // ------------------------------------------------------------------ registrar e reverter x trocar de dia/mês (c)

    private fun TestScope.abrirQuinzeComEventoPronto(vm: ConciliacaoViewModel) {
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()
        vm.evento("1", "03:36")
    }

    @Test
    fun `registrar do dia A em andamento seguido de AbrirDia B grava A e nao vaza evento`() = runTest {
        val vm = criar(); advanceUntilIdle()
        val eventos = coletarEventos(vm)
        abrirQuinzeComEventoPronto(vm)
        repo.portaoInserirExtrato = CompletableDeferred()
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.ocupado)

        vm.onAction(ConciliacaoAction.AbrirDia(d(16)))
        advanceUntilIdle()
        repo.portaoInserirExtrato!!.complete(Unit)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(d(16), s.diaSelecionado)
        assertFalse(s.ocupado)
        assertFalse(s.carregandoDia)
        assertEquals(d(16), s.divergencia!!.data)
        assertTrue(s.extratoRegistrado.isEmpty())
        assertEquals("o extrato de A foi gravado", 1, repo.extrato.size)
        assertTrue("evento vazou para o dia B: $eventos", eventos.isEmpty())
    }

    @Test
    fun `registrar em andamento recusa trocar de mes e conclui normalmente`() = runTest {
        val vm = criar(); advanceUntilIdle()
        val eventos = coletarEventos(vm)
        abrirQuinzeComEventoPronto(vm)
        repo.portaoInserirExtrato = CompletableDeferred()
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        advanceUntilIdle()

        vm.onAction(ConciliacaoAction.MesAnterior) // fecharia o dia no meio da gravação: recusado
        advanceUntilIdle()
        assertEquals(YearMonth.of(2026, 10), vm.uiState.value.mes)
        assertEquals(d(15), vm.uiState.value.diaSelecionado)

        repo.portaoInserirExtrato!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.ocupado)
        assertEquals(listOf(msg("Extrato registrado (1 evento(s))."), ), eventos)
        assertNotNull(vm.uiState.value.divergencia)
    }

    @Test
    fun `clique duplo em Registrar grava uma vez so`() = runTest {
        val vm = criar(); advanceUntilIdle()
        abrirQuinzeComEventoPronto(vm)
        repo.portaoInserirExtrato = CompletableDeferred()

        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        advanceUntilIdle()
        repo.portaoInserirExtrato!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repo.chamadasInserirExtrato)
        assertEquals(1, repo.extrato.size)
        assertFalse(vm.uiState.value.ocupado)
    }

    private fun TestScope.aplicadoNoQuinze(vm: ConciliacaoViewModel): Long {
        with(TestScopeAvanco { advanceUntilIdle() }) { prepararAplicacao(vm) }
        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()
        return repo.movimentos.single().id
    }

    @Test
    fun `reverter do dia A em andamento seguido de AbrirDia B reverte A e nao vaza evento`() = runTest {
        val vm = criar(); advanceUntilIdle()
        val eventos = coletarEventos(vm)
        val id = aplicadoNoQuinze(vm)
        eventos.clear() // o aviso de "aplicada" já foi consumido
        repo.portaoReverter = CompletableDeferred()
        vm.onAction(ConciliacaoAction.ReverterMovimento(id, "engano"))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.ocupado)

        vm.onAction(ConciliacaoAction.AbrirDia(d(16)))
        advanceUntilIdle()
        repo.portaoReverter!!.complete(Unit)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(d(16), s.diaSelecionado)
        assertFalse(s.ocupado)
        assertEquals(d(16), s.divergencia!!.data)
        assertNotNull("a reversão de A foi gravada", repo.movimentos.single().revertidoEm)
        assertTrue("evento vazou para o dia B: $eventos", eventos.isEmpty())
    }

    @Test
    fun `reverter em andamento recusa trocar de mes`() = runTest {
        val vm = criar(); advanceUntilIdle()
        val id = aplicadoNoQuinze(vm)
        repo.portaoReverter = CompletableDeferred()
        vm.onAction(ConciliacaoAction.ReverterMovimento(id, "engano"))
        advanceUntilIdle()

        vm.onAction(ConciliacaoAction.MesAnterior)
        advanceUntilIdle()
        assertEquals(YearMonth.of(2026, 10), vm.uiState.value.mes)
        assertEquals(d(15), vm.uiState.value.diaSelecionado)

        repo.portaoReverter!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.ocupado)
        assertTrue(vm.uiState.value.movimentosAtivos.isEmpty())
    }

    @Test
    fun `clique duplo em Reverter chama o repositorio uma vez e avisa que aguarde`() = runTest {
        val vm = criar(); advanceUntilIdle()
        val id = aplicadoNoQuinze(vm)
        val eventos = coletarEventos(vm)
        repo.portaoReverter = CompletableDeferred()

        vm.onAction(ConciliacaoAction.ReverterMovimento(id, "engano"))
        vm.onAction(ConciliacaoAction.ReverterMovimento(id, "engano"))
        advanceUntilIdle()
        repo.portaoReverter!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repo.chamadasReverter)
        assertEquals(
            listOf(msg("Aguarde a operação em andamento."), msg("Conciliação revertida.")),
            eventos
        )
    }
}
