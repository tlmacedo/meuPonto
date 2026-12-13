package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaReprocessado
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeContextoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.PreverReprocessamentoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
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
        obterEmprego,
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
        assertEquals(listOf(DiaReprocessado(d(15), 213, 224)), s.dias)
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

        vm.onAction(ReprocessamentoAction.AlterarDe(d(10)))

        val s = vm.uiState.value
        assertEquals(d(10), s.de)
        assertFalse(s.calculado)
        assertTrue(s.dias.isEmpty())
    }

    @Test
    fun `periodo invertido recusa o calculo com mensagem`() = runTest {
        val vm = criar()
        vm.onAction(ReprocessamentoAction.AlterarDe(d(25)))

        assertTrue(vm.uiState.value.periodoInvalido)
        vm.onAction(ReprocessamentoAction.Calcular)

        val s = vm.uiState.value
        assertEquals("O período é inválido: o fim vem antes do início.", s.erro)
        assertFalse(s.carregando)
    }

    @Test
    fun `falha do dia vira erro em portugues e limpar erro funciona`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        repo.datasComMovimentoDesconhecido += d(15)
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)

        val s = vm.uiState.value
        assertTrue(s.erro!!.startsWith("Não foi possível reprocessar o dia 15/10"))
        assertFalse(s.calculado)
        assertFalse(s.carregando)
        vm.onAction(ReprocessamentoAction.LimparErro)
        assertNull(vm.uiState.value.erro)
    }

    @Test
    fun `sem emprego cadastrado vira erro`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado
        val vm = criar()

        vm.onAction(ReprocessamentoAction.Calcular)

        assertEquals("Cadastre um emprego para reprocessar o banco de horas.", vm.uiState.value.erro)
    }
}
