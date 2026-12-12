package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Sugestão de decisão. Os casos de uso do domínio são os REAIS (só repositório e contexto são fakes):
 * o que a tela sugere precisa ser aceito pela prévia e pelo aplicar de verdade.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ConciliacaoViewModelSugestaoTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val fx = ConciliacaoVmFixture(mainDispatcherRule.testDispatcher)
    private val repo = fx.repo
    private fun d(dia: Int) = fx.d(dia)

    private fun TestScope.abrirComExtrato(vm: ConciliacaoViewModel, dia: Int, credito: String) {
        vm.onAction(ConciliacaoAction.AbrirDia(d(dia)))
        advanceUntilIdle()
        vm.evento("9", credito)
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        advanceUntilIdle()
    }

    private fun TestScope.aplicarSugestao(vm: ConciliacaoViewModel) {
        vm.onAction(ConciliacaoAction.UsarSugestao)
        vm.onAction(ConciliacaoAction.GerarPrevia)
        advanceUntilIdle()
        assertNull(vm.uiState.value.mensagemErro)
        assertNotNull("o domínio recusou a prévia que a tela sugeriu", vm.uiState.value.previa)
        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()
        assertNull(vm.uiState.value.mensagemErro)
    }

    @Test
    fun `sugestao e limitada ao retido pendente e o dominio a aceita`() = runTest {
        fx.ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 100) // diferença 108, pendente 100
        val vm = fx.criar(); advanceUntilIdle()
        val eventos = coletarEventos(vm)

        abrirComExtrato(vm, 15, "03:36")

        assertEquals("01:40", vm.uiState.value.sugestaoDecisao!!.minutos) // minOf(108, 100)
        aplicarSugestao(vm)
        val m = repo.movimentos.single()
        assertEquals(100, m.minutos)
        assertEquals(TipoMovimentoConciliacao.RESTITUIDO, m.tipo)
        assertEquals(listOf(msg("Extrato registrado (1 evento(s))."), msg("Conciliação aplicada.")), eventos)
    }

    @Test
    fun `diferenca positiva sem retido pendente nao sugere e a tela explica`() = runTest {
        fx.ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 0)
        val vm = fx.criar(); advanceUntilIdle()

        abrirComExtrato(vm, 15, "03:36")

        val s = vm.uiState.value
        assertNull(s.sugestaoDecisao)
        assertTrue(s.semRetidoParaSugerir)
    }

    @Test
    fun `sem diferenca ou sem extrato nao ha explicacao de retido`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.semRetidoParaSugerir) // sem extrato
    }

    @Test
    fun `a sugestao some depois de uma restituicao ativa`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        abrirComExtrato(vm, 15, "03:36")
        assertNotNull(vm.uiState.value.sugestaoDecisao)

        aplicarSugestao(vm)

        assertEquals(1, repo.movimentos.size)
        assertNull("não sugerir de novo o que já foi aplicado", vm.uiState.value.sugestaoDecisao)
        assertFalse(vm.uiState.value.semRetidoParaSugerir)
    }

    @Test
    fun `tolerancia revertida do dia 16 passa pela previa e pelo aplicar do dominio real`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        val eventos = coletarEventos(vm)
        abrirComExtrato(vm, 16, "01:30") // oficial 90 x app 100: diferença -10

        val sugestao = vm.uiState.value.sugestaoDecisao!!
        assertEquals(TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, sugestao.tipo)
        assertEquals(CategoriaHora.TOLERANCIA, sugestao.categoria)
        assertEquals("00:10", sugestao.minutos)

        vm.onAction(ConciliacaoAction.UsarSugestao)
        vm.onAction(ConciliacaoAction.GerarPrevia)
        advanceUntilIdle()
        assertNull(vm.uiState.value.mensagemErro)
        assertEquals(331 - 10, vm.uiState.value.previa!!.bancoDepoisMin)
        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()

        assertNull(vm.uiState.value.mensagemErro)
        val m = repo.movimentos.single()
        assertEquals(TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, m.tipo)
        assertEquals(listOf(-10), repo.ajustes.ajustes.map { it.minutos })
        assertEquals(msg("Conciliação aplicada."), eventos.last())
        assertNull("a sugestão some com a tolerância ativa", vm.uiState.value.sugestaoDecisao)
    }

    @Test
    fun `UsarSugestao e ignorada enquanto ha operacao em andamento`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        abrirComExtrato(vm, 15, "03:36")
        vm.evento("10", "00:01")
        repo.portaoInserirExtrato = CompletableDeferred()
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.bloqueado)

        vm.onAction(ConciliacaoAction.UsarSugestao)

        assertTrue(vm.uiState.value.decisoesForm.isEmpty())
        repo.portaoInserirExtrato!!.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `usar a sugestao nao duplica uma linha igual digitada com outro formato dos minutos`() = runTest {
        val vm = fx.criar(); advanceUntilIdle()
        abrirComExtrato(vm, 15, "03:36")
        val sugestao = vm.uiState.value.sugestaoDecisao!!
        vm.onAction(ConciliacaoAction.AdicionarDecisao(sugestao.copy(minutos = "1:48")))

        vm.onAction(ConciliacaoAction.UsarSugestao)

        assertEquals(1, vm.uiState.value.decisoesForm.size)
    }
}
