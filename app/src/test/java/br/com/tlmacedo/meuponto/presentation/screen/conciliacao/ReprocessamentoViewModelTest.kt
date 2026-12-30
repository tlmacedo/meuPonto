package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaReprocessado
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeContextoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.PreverReprocessamentoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TextoEmprego
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class ReprocessamentoViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val fuso = ZoneId.of("America/Boa_Vista")
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao()
    private val obterEmprego = mockk<ObterEmpregoAtivoUseCase>()
    private val emprego = mockk<Emprego>(relaxed = true) { every { id } returns 1L }
    private fun d(dia: Int) = LocalDate.of(2026, 10, dia)

    private fun criar() = ReprocessamentoViewModel(
        contextoDeTeste(), resolvedorDeTeste(), obterEmprego,
        PreverReprocessamentoUseCase(repo, ctx, mainDispatcherRule.testDispatcher),
        Clock.fixed(d(20).atStartOfDay(fuso).toInstant(), fuso)
    )

    private fun pago(data: LocalDate, minutos: Int) = ConciliacaoMovimento(
        id = 1, empregoId = 1L, dataReferencia = data, categoria = CategoriaHora.DIURNA, tipo = TipoMovimentoConciliacao.PAGO,
        minutos = minutos, chaveIdempotencia = "k$data", extratoEventoId = null, competencia = null, justificativa = "x",
        ajusteSaldoId = null, criadoEm = LocalDateTime.of(2026, 10, 20, 8, 0), revertidoEm = null
    )

    @Test
    fun `comeca no mes corrente ate hoje sem calcular nada`() = runTest {
        val s = criar().uiState.value
        assertEquals(d(1), s.de)
        assertEquals(d(20), s.ate)
        assertFalse(s.calculado)
        assertFalse(s.carregando)
        assertFalse(s.nadaAReprocessar)
    }

    @Test
    fun `calcular lista os dias afetados e nao grava`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        repo.movimentos += pago(d(15), 213)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)

        val s = vm.uiState.value
        assertTrue(s.calculado)
        assertEquals(listOf(DiaReprocessado(d(15), decididoMin = 213, retidoAtualMin = 224)), s.dias)
        assertFalse(s.nadaAReprocessar)
        assertEquals(0, repo.chamadasAplicar)
    }

    @Test
    fun `sem dias afetados mostra o estado vazio`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)

        assertTrue(vm.uiState.value.nadaAReprocessar)
    }

    @Test
    fun `trocar o periodo descarta a lista anterior`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        repo.movimentos += pago(d(15), 213)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        val vm = criar()
        vm.onAction(ReprocessamentoAction.Calcular)

        vm.onAction(ReprocessamentoAction.AlterarPeriodo(d(10), vm.uiState.value.ate))

        val s = vm.uiState.value
        assertEquals(d(10), s.de)
        assertFalse(s.calculado)
        assertTrue(s.dias.isEmpty())
    }

    @Test
    fun `periodo invertido recusa o calculo com mensagem`() = runTest {
        val vm = criar()
        vm.onAction(ReprocessamentoAction.AlterarPeriodo(d(25), vm.uiState.value.ate))

        assertTrue(vm.uiState.value.periodoInvalido)
        vm.onAction(ReprocessamentoAction.Calcular)

        val s = vm.uiState.value
        assertEquals("O período é inválido: o fim vem antes do início.", s.erro)
        assertFalse(s.carregando)
    }

    @Test
    fun `falha do dia vira erro em portugues e calcular de novo limpa o erro`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        repo.datasComMovimentoDesconhecido += d(15)
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)

        val s = vm.uiState.value
        assertTrue(s.erro!!.startsWith("Não foi possível reprocessar o dia 15/10"))
        assertFalse(s.calculado)
        assertFalse(s.carregando)

        // O dado volta ao normal e o usuário tenta de novo: o erro some e o resultado aparece.
        repo.datasComMovimentoDesconhecido.clear()
        vm.onAction(ReprocessamentoAction.Calcular)
        assertNull(vm.uiState.value.erro)
        assertTrue(vm.uiState.value.calculado)
    }

    @Test
    fun `sem emprego cadastrado vira erro`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)

        assertEquals("Cadastre um emprego para reprocessar o banco de horas.", vm.uiState.value.erro)
    }

    // --- Reentrada, corrida entre prévias e falhas do emprego ---

    @Test
    fun `reabrir a tela com resultado velho recalcula`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        repo.movimentos += pago(d(15), 213)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        val vm = criar()
        vm.onAction(ReprocessamentoAction.Calcular)
        assertEquals(1, vm.uiState.value.dias.size)

        // O dia foi conciliado fora desta tela: o retido atual agora bate com o decidido.
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)
        vm.onAction(ReprocessamentoAction.AoEntrar)

        assertTrue(vm.uiState.value.dias.isEmpty())
        assertTrue(vm.uiState.value.nadaAReprocessar)
    }

    @Test
    fun `entrar na tela sem resultado anterior nao calcula nada`() = runTest {
        val vm = criar()

        vm.onAction(ReprocessamentoAction.AoEntrar)

        assertFalse(vm.uiState.value.calculado)
        assertFalse(vm.uiState.value.carregando)
        assertEquals(0, ctx.leiturasResumo)
    }

    @Test
    fun `previa do periodo antigo suspensa e descartada quando outro periodo termina primeiro`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        repo.movimentos += pago(d(15), 213)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        val portaoA = CompletableDeferred<Unit>()
        ctx.portaoResumo = portaoA // só a primeira leitura (período A) espera; o gate é cancelável
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular) // período A (01 a 20), suspensa no dia 15
        assertTrue(vm.uiState.value.carregando)
        vm.onAction(ReprocessamentoAction.AlterarPeriodo(d(10), vm.uiState.value.ate)) // trocar para B cancela A
        vm.onAction(ReprocessamentoAction.Calcular) // período B (10 a 20)
        portaoA.completeExceptionally(IllegalStateException("falha tardia de A"))

        val s = vm.uiState.value
        assertEquals(d(10), s.de)
        assertTrue(s.calculado)
        assertFalse(s.carregando)
        assertNull(s.erro) // a falha tardia de A não vira erro em B
        assertEquals(listOf(DiaReprocessado(d(15), 213, 224)), s.dias)
    }

    @Test
    fun `calcular duas vezes com carregando chama o use case uma vez`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        repo.movimentos += pago(d(15), 213)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        ctx.portaoResumo = CompletableDeferred()
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)
        vm.onAction(ReprocessamentoAction.Calcular)

        assertTrue(vm.uiState.value.carregando)
        assertEquals(1, ctx.leiturasResumo)
        coVerify(exactly = 1) { obterEmprego() }
    }

    @Test
    fun `alterar o periodo durante o calculo volta a nao carregando e esvazia a lista`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        repo.movimentos += pago(d(15), 213)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        ctx.portaoResumo = CompletableDeferred()
        val vm = criar()
        vm.onAction(ReprocessamentoAction.Calcular)
        assertTrue(vm.uiState.value.carregando)

        vm.onAction(ReprocessamentoAction.AlterarPeriodo(d(10), vm.uiState.value.ate))

        val s = vm.uiState.value
        assertFalse(s.carregando)
        assertFalse(s.calculado)
        assertTrue(s.dias.isEmpty())
    }

    @Test
    fun `erro do emprego ativo mostra a mensagem dele`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Erro(TextoEmprego.OBTER_ATIVO_FALHOU.texto("Banco indisponível"))
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)

        assertEquals("Erro ao obter emprego ativo: Banco indisponível", vm.uiState.value.erro)
        assertFalse(vm.uiState.value.carregando)
    }

    @Test
    fun `excecao ao obter o emprego cai na mensagem generica sem deixar carregando preso`() = runTest {
        coEvery { obterEmprego() } throws IllegalStateException("boom")
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)

        val s = vm.uiState.value
        assertEquals("Não foi possível calcular a prévia do reprocessamento.", s.erro)
        assertFalse(s.carregando)
        assertFalse(s.calculado)
    }

    @Test
    fun `falha sem mensagem usa a mensagem generica`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        val usecase = mockk<PreverReprocessamentoUseCase>()
        coEvery { usecase(any(), any(), any()) } returns Result.failure(Exception())
        val vm = ReprocessamentoViewModel(contextoDeTeste(), resolvedorDeTeste(), obterEmprego, usecase, Clock.fixed(d(20).atStartOfDay(fuso).toInstant(), fuso))

        vm.onAction(ReprocessamentoAction.Calcular)

        assertEquals("Não foi possível calcular a prévia do reprocessamento.", vm.uiState.value.erro)
        assertFalse(vm.uiState.value.carregando)
    }
}
