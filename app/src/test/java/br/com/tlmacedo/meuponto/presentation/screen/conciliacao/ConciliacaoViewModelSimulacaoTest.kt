package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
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

/** Bloco de simulação (estimativa): aparece com minutos PAGO, é só cálculo e nunca grava. Salário de teste FICTÍCIO de 6.000,00. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConciliacaoViewModelSimulacaoTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val fx = ConciliacaoVmFixture(mainDispatcherRule.testDispatcher)

    private fun ConciliacaoViewModel.pago(
        minutos: String, categoria: CategoriaHora = CategoriaHora.DIURNA, competencia: String = ""
    ) = onAction(
        ConciliacaoAction.AdicionarDecisao(
            DecisaoForm(categoria = categoria, tipo = TipoMovimentoConciliacao.PAGO, minutos = minutos, competencia = competencia, justificativa = "Folha")
        )
    )

    private fun TestScope.abrir15(vm: ConciliacaoViewModel) {
        vm.onAction(ConciliacaoAction.AbrirDia(fx.d(15)))
        advanceUntilIdle()
    }

    @Test
    fun `simulacao_aparece_com_movimento_pago`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("03:33")
        advanceUntilIdle()
        val s = vm.uiState.value
        assertTrue(s.exibirSimulacao)
        assertEquals(159.75, s.simulacao!!.valorExtras, 0.01)
        assertEquals(0.0, s.simulacao!!.adicionalNoturno, 0.0)
        assertFalse(s.ocupado)
    }

    @Test
    fun `movimento PAGO aplicado alimenta a simulacao sem contar duas vezes`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("03:33")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        advanceUntilIdle()
        assertEquals(159.75, vm.uiState.value.simulacao!!.valorExtras, 0.01) // prévia não soma de novo
        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()
        assertEquals(1, fx.repo.movimentos.size)
        assertEquals(159.75, vm.uiState.value.simulacao!!.valorExtras, 0.01)
        // A mesma decisão digitada outra vez já está contada no movimento ativo.
        vm.pago("03:33")
        advanceUntilIdle()
        assertEquals(159.75, vm.uiState.value.simulacao!!.valorExtras, 0.01)
    }

    @Test
    fun `decisoes PAGO repetidas contam uma vez e texto invalido e ignorado`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("01:00"); vm.pago("1:00"); vm.pago("lixo")
        advanceUntilIdle()
        assertEquals(45.0, vm.uiState.value.simulacao!!.valorExtras, 0.001) // 30 × 1,5 × 1h, uma vez só
    }

    @Test
    fun `noturno e convertido pela hora noturna da versao`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("02:30", CategoriaHora.NOTURNA) // 150 min × 3600 ÷ 3150 = 171,4 → 171 min convertidos
        advanceUntilIdle()
        val sim = vm.uiState.value.simulacao!!
        assertEquals(30.0 * 1.5 * 150 / 60, sim.valorExtras, 1e-9)
        assertEquals(30.0 * 0.2 * 171 / 60, sim.adicionalNoturno, 1e-9)
    }

    @Test
    fun `sem_pago_nao_mostra_bloco`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.decisao("01:48") // RESTITUIDO
        advanceUntilIdle()
        assertFalse(vm.uiState.value.exibirSimulacao)
        assertNull(vm.uiState.value.simulacao)
        assertNull(vm.uiState.value.erroSimulacao)
    }

    @Test
    fun `contracheque_gera_diferenca_informativa_sem_gravar`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("03:33")
        advanceUntilIdle()
        vm.onAction(ConciliacaoAction.AlterarContracheque("200,00"))
        advanceUntilIdle()
        assertEquals(40.25, vm.uiState.value.diferencaContracheque!!, 0.001)
        vm.onAction(ConciliacaoAction.AlterarContracheque("159,75"))
        assertEquals(0.0, vm.uiState.value.diferencaContracheque!!, 0.001)
        vm.onAction(ConciliacaoAction.AlterarContracheque("abc"))
        assertNull(vm.uiState.value.diferencaContracheque)
        advanceUntilIdle()
        // Nada gravado: nenhum movimento, extrato ou prévia; nada ocupado.
        assertTrue(fx.repo.movimentos.isEmpty())
        assertTrue(fx.repo.extrato.isEmpty())
        assertNull(vm.uiState.value.previa)
        assertFalse(vm.uiState.value.ocupado)
    }

    @Test
    fun `salario_pedido_quando_nao_ha_cargo`() = runTest {
        coEvery { fx.salarioVigente.invoke(any(), any()) } returns null
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("03:33")
        advanceUntilIdle()
        var s = vm.uiState.value
        assertNull(s.simulacao)
        assertTrue(s.pedeSalario)
        assertTrue(s.erroSimulacao!!.startsWith("Informe o salário para simular"))

        vm.onAction(ConciliacaoAction.AlterarSalarioSimulacao("5.000,00"))
        advanceUntilIdle()
        s = vm.uiState.value
        assertEquals(5000.0, s.simulacao!!.salarioUsado, 0.0)
        assertEquals(5000.0 / 200 * 1.5 * 213 / 60, s.simulacao!!.valorExtras, 1e-9)
        assertTrue("o campo de salário não some ao digitar", s.pedeSalario)
        assertNull(s.erroSimulacao)
    }

    @Test
    fun `salario digitado invalido nao quebra e e sinalizado`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("01:00")
        vm.onAction(ConciliacaoAction.AlterarSalarioSimulacao("12d"))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.salarioTextoInvalido)
        assertEquals(6000.0, vm.uiState.value.simulacao!!.salarioUsado, 0.0) // segue com o do cargo
    }

    @Test
    fun `mudar de dia descarta a simulacao e os campos`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("03:33")
        vm.onAction(ConciliacaoAction.AlterarSalarioSimulacao("5.000,00"))
        vm.onAction(ConciliacaoAction.AlterarContracheque("100,00"))
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.simulacao)

        vm.onAction(ConciliacaoAction.VoltarParaLista)
        advanceUntilIdle()
        var s = vm.uiState.value
        assertNull(s.simulacao); assertEquals("", s.salarioTexto); assertEquals("", s.contrachequeTexto); assertFalse(s.pedeSalario)

        vm.onAction(ConciliacaoAction.AbrirDia(fx.d(16)))
        advanceUntilIdle()
        s = vm.uiState.value
        assertNull(s.simulacao)
        assertFalse(s.exibirSimulacao)
    }

    @Test
    fun `decisao PAGO igual a movimento ativo conta uma vez so`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("03:33")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        advanceUntilIdle()
        vm.onAction(ConciliacaoAction.Aplicar)
        advanceUntilIdle()
        vm.pago("03:33") // mesma decisão (categoria, competência, minutos) do movimento ativo
        advanceUntilIdle()
        assertEquals(213, vm.uiState.value.minutosPagosParaSimular().totalMin)
        assertEquals(159.75, vm.uiState.value.simulacao!!.valorExtras, 0.01)
    }

    @Test
    fun `previa nao e somada aos minutos da simulacao`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("01:00")
        advanceUntilIdle()
        val antes = vm.uiState.value.minutosPagosParaSimular()
        vm.onAction(ConciliacaoAction.GerarPrevia)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.previa)
        assertEquals(antes, vm.uiState.value.minutosPagosParaSimular())
        assertEquals(60, antes.totalMin)
    }

    @Test
    fun `decisao PAGO duplicada no formulario conta uma vez so`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("01:00"); vm.pago("01:00")
        advanceUntilIdle()
        assertEquals(60, vm.uiState.value.minutosPagosParaSimular().totalMin)
    }

    @Test
    fun `diferenca nunca e calculada contra simulacao antiga`() = runTest {
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("03:33")
        advanceUntilIdle()
        vm.onAction(ConciliacaoAction.AlterarContracheque("200,00"))
        assertEquals(40.25, vm.uiState.value.diferencaContracheque!!, 0.001)

        // Muda o salário e NÃO deixa o coletor rodar: a simulação antiga ainda está no estado, mas não vale.
        vm.onAction(ConciliacaoAction.AlterarSalarioSimulacao("5.000,00"))
        assertNull(vm.uiState.value.simulacaoVigente)
        assertNull(vm.uiState.value.diferencaContracheque)

        advanceUntilIdle()
        // 5000 ÷ 200 × 1,5 × 213 ÷ 60 = 133,125 -> 133,13; 200,00 - 133,13 = 66,87
        assertEquals(66.87, vm.uiState.value.diferencaContracheque!!, 0.001)
    }

    @Test
    fun `mudar a chave zera a simulacao mesmo quando a nova falha`() = runTest {
        coEvery { fx.salarioVigente.invoke(any(), any()) } returns null
        val vm = fx.criar()
        advanceUntilIdle()
        abrir15(vm)
        vm.pago("03:33")
        vm.onAction(ConciliacaoAction.AlterarSalarioSimulacao("5.000,00"))
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.simulacao)
        vm.onAction(ConciliacaoAction.AlterarContracheque("200,00"))

        vm.onAction(ConciliacaoAction.AlterarSalarioSimulacao("")) // volta a não haver salário
        advanceUntilIdle()
        val s = vm.uiState.value
        assertNull(s.simulacao)
        assertNull(s.chaveDaSimulacao)
        assertNull(s.diferencaContracheque)
    }

    // ---------------------------------------------------------------- parsing e conversões puras

    @Test
    fun `parsing monetario pt-BR`() {
        assertEquals(1234.56, ValorMonetario.analisar("1.234,56")!!, 0.0)
        assertEquals(1234.5, ValorMonetario.analisar("1234,5")!!, 0.0)
        assertEquals(1234.0, ValorMonetario.analisar("1.234")!!, 0.0) // ponto é milhar
        assertEquals(50.0, ValorMonetario.analisar("R$ 50,00")!!, 0.0)
        assertEquals(1_234_567.89, ValorMonetario.analisar("1.234.567,89")!!, 0.0)
        listOf("", "  ", "abc", "12d", "NaN", "Infinity", "0x10", "1e3", "-5,00", "1234.56", "1,234.56", "1,2,3", "1.23", ",50", "12,345", "99999999,00")
            .forEach { assertNull("deveria recusar '$it'", ValorMonetario.analisar(it, permitirZero = true)) }
    }

    @Test
    fun `zero so vale para o contracheque`() {
        assertNull(ValorMonetario.analisar("0,00"))
        assertEquals(0.0, ValorMonetario.analisar("0,00", permitirZero = true)!!, 0.0)
    }

    @Test
    fun `formatacao em reais pt-BR`() {
        assertEquals("R$ 1.234,56", ValorMonetario.formatar(1234.56))
        assertEquals("R$ 159,75", ValorMonetario.formatar(159.75))
    }

    @Test
    fun `conversao noturna usa Long, arredonda ao minuto e protege duracao invalida`() {
        assertEquals(171, converterNoturnoParaHoraReduzida(150, 3150))
        assertEquals(60, converterNoturnoParaHoraReduzida(60, 3600))
        assertEquals(0, converterNoturnoParaHoraReduzida(0, 3150))
        assertEquals(150, converterNoturnoParaHoraReduzida(150, 0))
        assertEquals(150, converterNoturnoParaHoraReduzida(150, null))
        assertEquals(1_000_000, converterNoturnoParaHoraReduzida(1_000_000, 3600))
    }
}
