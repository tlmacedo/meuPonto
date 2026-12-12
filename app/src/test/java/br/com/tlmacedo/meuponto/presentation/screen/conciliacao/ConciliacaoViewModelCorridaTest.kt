package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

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
import kotlinx.coroutines.test.StandardTestDispatcher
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
        obterEmprego, listar, repo, RegistrarExtratoOficialUseCase(repo),
        CalcularDivergenciaDiaUseCase(repo, ctx), ConciliarExcedenteUseCase(repo, ctx),
        ReverterConciliacaoUseCase(repo), Clock.fixed(d(20).atStartOfDay(fuso).toInstant(), fuso)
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

    private class TestScopeAvanco(val avancar: () -> Unit) {
        operator fun invoke() = avancar()
    }

    @Test
    fun `aplicar do dia A em andamento nao toca o estado do dia B`() = runTest {
        val avanco = TestScopeAvanco { advanceUntilIdle() }
        val vm = criar(); advanceUntilIdle()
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
}
