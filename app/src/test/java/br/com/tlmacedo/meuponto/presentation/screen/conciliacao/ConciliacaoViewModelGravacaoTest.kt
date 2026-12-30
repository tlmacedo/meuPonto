package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ListarDiasParaConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TextoEmprego
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Gravou mas não releu, mensagens da reversão, movimento de versão futura, erros visíveis e a recarga da
 * lista que as ações disparam. Dispatcher PADRÃO: as corrotinas só andam em advanceUntilIdle.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ConciliacaoViewModelGravacaoTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val fx = ConciliacaoVmFixture(mainDispatcherRule.testDispatcher)
    private val repo = fx.repo
    private fun d(dia: Int) = fx.d(dia)

    /** Abre 15/10, registra o extrato (216 min), monta uma decisão de 01:48 e gera a prévia. */
    private fun TestScope.comPreviaPronta(vm: ConciliacaoViewModel) {
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()
        vm.evento("1", "03:36")
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        advanceUntilIdle()
        vm.decisao("01:48")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.podeAplicar)
    }

    private fun TestScope.aplicado(vm: ConciliacaoViewModel): Long {
        comPreviaPronta(vm)
        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()
        return repo.movimentos.single().id
    }

    // ------------------------------------------------------------------ (d) gravou mas não releu

    @Test
    fun `aplicar grava mas a releitura falha e a tela diz isso sem apagar a gravacao`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        val eventos = coletarEventos(vm)
        comPreviaPronta(vm)
        eventos.clear() // descarta o aviso do extrato; interessa só o do aplicar
        repo.falharLeituraMovimentos = true // só a releitura PÚBLICA falha; a leitura da transação não

        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals("a gravação aconteceu", 1, repo.movimentos.size)
        assertFalse(s.ocupado)
        assertFalse(s.carregandoDia)
        assertNull(s.divergencia)
        assertTrue(s.movimentos.isEmpty())
        assertTrue(s.erroDivergencia!!.contains("gravação foi feita"))
        assertNull(s.previa)
        assertTrue(s.decisoesForm.isEmpty())
        assertEquals(listOf(msg("Conciliação aplicada.")), eventos)
    }

    @Test
    fun `reverter grava mas a releitura falha e a tela diz isso`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        val id = aplicado(vm)
        val eventos = coletarEventos(vm)
        repo.falharLeituraMovimentos = true

        vm.onAction(ConciliacaoAction.ReverterMovimento(id, "engano"))
        advanceUntilIdle()

        val s = vm.uiState.value
        assertNotNull("a reversão foi gravada", repo.movimentos.single().revertidoEm)
        assertFalse(s.ocupado)
        assertNull(s.divergencia)
        assertTrue(s.erroDivergencia!!.contains("gravação foi feita"))
        assertEquals(listOf(msg("Conciliação revertida.")), eventos)
    }

    // ------------------------------------------------------------------ mensagens da reversão

    @Test
    fun `reverter sem ajuste original avisa que nada foi creditado ou debitado`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        val id = aplicado(vm)
        repo.ajustes.ajustes.clear() // o ajuste original sumiu
        val eventos = coletarEventos(vm)

        vm.onAction(ConciliacaoAction.ReverterMovimento(id, "engano"))
        advanceUntilIdle()

        assertEquals(
            listOf(msg("Conciliação revertida; o ajuste original já não existia e nada foi creditado ou debitado.")),
            eventos
        )
    }

    @Test
    fun `reverter movimento ja revertido avisa que nada foi alterado`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        val id = aplicado(vm)
        // Outra sessão/aparelho reverteu antes: o carimbo já existe quando o pedido chega.
        repo.reverterMovimento(id, java.time.LocalDateTime.of(2026, 12, 1, 9, 0)) { it }
        val eventos = coletarEventos(vm)

        vm.onAction(ConciliacaoAction.ReverterMovimento(id, "engano"))
        advanceUntilIdle()

        assertEquals(listOf(msg("Esse movimento já estava revertido; nada foi alterado.")), eventos)
        assertEquals("sem novo ajuste inverso", 2, repo.ajustes.ajustes.size)
    }

    @Test
    fun `reverter durante operacao em andamento avisa para aguardar`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        val id = aplicado(vm)
        repo.portoesExtratoPorData[d(15)] = CompletableDeferred() // a releitura do dia fica presa: carregandoDia
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.bloqueado)
        val eventos = coletarEventos(vm)

        vm.onAction(ConciliacaoAction.ReverterMovimento(id, "engano"))
        advanceUntilIdle()

        assertEquals(listOf(msg("Aguarde a operação em andamento.")), eventos)
        assertEquals(0, repo.chamadasReverter)
        repo.portoesExtratoPorData[d(15)]!!.complete(Unit)
    }

    // ------------------------------------------------------------------ (e) movimento desconhecido

    @Test
    fun `abrir dia com movimento de versao futura mostra erro e nao calcula divergencia`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        repo.datasComMovimentoDesconhecido += d(15)

        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(
            "Há movimentos de conciliação desta data criados por uma versão mais nova do app; atualize o app antes de conciliar.",
            s.erroDivergencia
        )
        assertNull(s.divergencia)
        assertFalse(s.carregandoDia)
    }

    @Test
    fun `lista com movimento de versao futura mostra o erro com a acao de atualizar o app`() = runTest {
        repo.datasComMovimentoDesconhecido += d(15)
        val vm = fx.criar(); advanceUntilIdle()

        val erro = vm.uiState.value.erroLista!!
        assertTrue(erro, erro.startsWith("Não foi possível calcular o dia 15/10: "))
        assertTrue(erro, erro.endsWith("Atualize o app para conciliar este mês."))
    }

    // ------------------------------------------------------------------ nits de navegação e erros

    @Test
    fun `trocar de mes com o dia carregando e recusado`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        repo.portoesExtratoPorData[d(15)] = CompletableDeferred()
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.carregandoDia)

        vm.onAction(ConciliacaoAction.MesAnterior)
        advanceUntilIdle()

        assertEquals(d(15), vm.uiState.value.diaSelecionado)
        assertEquals(10, vm.uiState.value.mes.monthValue)
        repo.portoesExtratoPorData[d(15)]!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.carregandoDia)
    }

    @Test
    fun `abrir dia futuro deixa o erro na lista e Dispensar aviso limpa`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()

        vm.onAction(ConciliacaoAction.AbrirDia(d(21)))
        advanceUntilIdle()

        val s = vm.uiState.value
        assertNull(s.diaSelecionado)
        assertEquals("Não é possível conciliar um dia futuro.", s.mensagemErro) // a lista renderiza este texto
        vm.onAction(ConciliacaoAction.LimparErro)
        assertNull(vm.uiState.value.mensagemErro)
    }

    @Test
    fun `abrir dia sem emprego carregado mostra erro em vez de silencio`() = runTest {
        coEvery { fx.obterEmprego() } returns
            br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase.Resultado.Erro(TextoEmprego.OBTER_ATIVO_FALHOU.texto("falhou"))
        val vm = fx.criar(); advanceUntilIdle()

        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()

        val s = vm.uiState.value
        assertNull(s.diaSelecionado)
        assertTrue(s.mensagemErro!!.contains("emprego"))
    }

    // ------------------------------------------------------------------ (i) recarga da lista x erro do dia

    /**
     * A ação (registrar, aplicar ou reverter) dispara a recarga da lista ao terminar; se a recarga ainda
     * está em andamento quando outra ação FALHA, o erro do dia precisa sobreviver à chegada da lista.
     */
    private fun TestScope.recargaNaoApagaErro(acaoQueRecarrega: TestScope.(ConciliacaoViewModel, () -> Unit) -> Unit) {
        val liberar = CompletableDeferred<Unit>()
        var segurar = false
        val listar = mockk<ListarDiasParaConciliacaoUseCase>()
        coEvery { listar(1L, any(), any()) } coAnswers {
            if (segurar) withContext(NonCancellable) { liberar.await() }
            Result.success(emptyList())
        }
        val vm = fx.criar(listar = listar); advanceUntilIdle()

        // A lambda prepara o dia e chama segurar() logo antes da ação que dispara a recarga: a lista fica presa.
        acaoQueRecarrega(vm) { segurar = true }
        vm.onAction(ConciliacaoAction.Aplicar) // falha: "Gere a prévia antes de aplicar."
        advanceUntilIdle()
        val erro = vm.uiState.value.mensagemErro
        assertEquals("Gere a prévia antes de aplicar.", erro)

        liberar.complete(Unit)
        advanceUntilIdle()

        assertEquals("o erro do dia sobrevive à chegada da lista", erro, vm.uiState.value.mensagemErro)
        assertFalse(vm.uiState.value.carregandoLista)
    }

    @Test
    fun `recarga da lista disparada pelo registrar nao apaga o erro de uma acao que falhou`() = runTest {
        recargaNaoApagaErro { vm, segurar ->
            vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
            advanceUntilIdle()
            vm.evento("1", "03:36")
            segurar()
            vm.onAction(ConciliacaoAction.RegistrarExtrato)
            advanceUntilIdle()
        }
    }

    @Test
    fun `recarga da lista disparada pelo aplicar nao apaga o erro de uma acao que falhou`() = runTest {
        recargaNaoApagaErro { vm, segurar ->
            vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
            advanceUntilIdle()
            vm.evento("1", "03:36")
            vm.onAction(ConciliacaoAction.RegistrarExtrato)
            advanceUntilIdle()
            vm.decisao("01:48")
            vm.onAction(ConciliacaoAction.GerarPrevia)
            advanceUntilIdle()
            segurar()
            vm.onAction(ConciliacaoAction.Aplicar)
            advanceUntilIdle()
        }
    }

    @Test
    fun `recarga da lista disparada pelo reverter nao apaga o erro de uma acao que falhou`() = runTest {
        recargaNaoApagaErro { vm, segurar ->
            vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
            advanceUntilIdle()
            vm.evento("1", "03:36")
            vm.onAction(ConciliacaoAction.RegistrarExtrato)
            advanceUntilIdle()
            vm.decisao("01:48")
            vm.onAction(ConciliacaoAction.GerarPrevia)
            advanceUntilIdle()
            vm.onAction(ConciliacaoAction.Aplicar)
            advanceUntilIdle()
            segurar()
            vm.onAction(ConciliacaoAction.ReverterMovimento(repo.movimentos.single().id, "engano"))
            advanceUntilIdle()
        }
    }
}
