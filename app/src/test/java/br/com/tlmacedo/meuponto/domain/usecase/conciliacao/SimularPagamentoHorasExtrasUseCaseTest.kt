package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.cargo.ObterSalarioVigenteUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SimularPagamentoHorasExtrasUseCaseTest {

    private val data = LocalDate.of(2026, 10, 15)
    private val salario = mockk<ObterSalarioVigenteUseCase>()
    private val versoes = mockk<VersaoJornadaRepository>()
    private val useCase = SimularPagamentoHorasExtrasUseCase(salario, versoes)

    private fun versao(divisor: Int = 200, he: Int = 50, noturno: Int = 20) = VersaoJornada(
        empregoId = 1, dataInicio = LocalDate.of(2026, 1, 1), divisorHoraMensal = divisor,
        adicionalHoraExtraPercentual = he, adicionalNoturnoPercentual = noturno
    )

    private fun preparar(salarioDoCargo: Double? = 6000.0, versao: VersaoJornada? = versao()) {
        coEvery { salario.invoke(1L, any()) } returns salarioDoCargo
        coEvery { versoes.buscarPorEmpregoEData(1L, any()) } returns versao
    }

    @Test
    fun `simula_15_10_com_salario_ficticio`() = runTest {
        preparar()
        val r = useCase(1L, data, minutosExtrasPagos = 213, minutosNoturnosConvertidos = 175).getOrThrow()
        assertEquals(159.75, r.valorExtras, 0.01)
        assertEquals(17.50, r.adicionalNoturno, 0.01)
        assertEquals(6000.0, r.salarioUsado, 0.0)
        assertEquals(200, r.divisor)
        assertEquals(50, r.adicionalExtrasPercentual)
        assertEquals(20, r.adicionalNoturnoPercentual)
        assertTrue(r.estimativa)
        assertEquals(177.25, r.total, 0.01)
    }

    @Test
    fun `sem_cargo_pede_salario`() = runTest {
        preparar(salarioDoCargo = null)
        val r = useCase(1L, data, 60, 0)
        assertTrue(r.isFailure)
        assertTrue(r.exceptionOrNull()!!.pedeSalario())
        assertTrue(r.exceptionOrNull()!!.cause is SalarioNecessarioException)
        assertEquals("Informe o salário para simular: não há cargo cadastrado para ${data.dayOfMonth}/${data.monthValue}/${data.year}.", r.fraseDaFalha())
    }

    @Test
    fun `salario_informado_substitui_o_do_cargo`() = runTest {
        preparar(salarioDoCargo = 6000.0)
        val r = useCase(1L, data, 60, 0, salarioInformado = 4000.0).getOrThrow()
        assertEquals(4000.0, r.salarioUsado, 0.0)
        assertEquals(30.0, r.valorExtras, 0.001) // 4000/200 × 1,5 × 1h
    }

    @Test
    fun `salario_informado_resolve_quando_nao_ha_cargo`() = runTest {
        preparar(salarioDoCargo = null)
        assertEquals(30.0, useCase(1L, data, 60, 0, salarioInformado = 4000.0).getOrThrow().valorExtras, 0.001)
    }

    @Test
    fun `salario_informado_invalido_falha`() = runTest {
        preparar()
        assertTrue(useCase(1L, data, 60, 0, salarioInformado = 0.0).isFailure)
        assertTrue(useCase(1L, data, 60, 0, salarioInformado = -5.0).isFailure)
        assertTrue(useCase(1L, data, 60, 0, salarioInformado = Double.NaN).isFailure)
    }

    @Test
    fun `reajuste_retroativo_muda_so_a_simulacao`() = runTest {
        preparar(salarioDoCargo = 6000.0)
        val antes = useCase(1L, data, 60, 0).getOrThrow()
        preparar(salarioDoCargo = 7000.0) // reajuste retroativo passa a valer na data
        val depois = useCase(1L, data, 60, 0).getOrThrow()
        assertEquals(45.0, antes.valorExtras, 0.001)
        assertEquals(52.5, depois.valorExtras, 0.001)
        assertEquals(7000.0, depois.salarioUsado, 0.0)
    }

    @Test
    fun `minutos_negativos_falham`() = runTest {
        preparar()
        assertTrue(useCase(1L, data, -1, 0).isFailure)
        assertTrue(useCase(1L, data, 0, -1).isFailure)
    }

    @Test
    fun `divisor e adicionais customizados`() = runTest {
        preparar(versao = versao(divisor = 220, he = 100, noturno = 25))
        val r = useCase(1L, data, 120, 60).getOrThrow()
        // 6000/220 = 27,2727...; extras: ×2 × 2h; noturno: ×0,25 × 1h
        assertEquals(6000.0 / 220 * 2.0 * 2, r.valorExtras, 1e-9)
        assertEquals(6000.0 / 220 * 0.25, r.adicionalNoturno, 1e-9)
        assertEquals(220, r.divisor)
    }

    @Test
    fun `zero minutos devolve zero`() = runTest {
        preparar()
        val r = useCase(1L, data, 0, 0).getOrThrow()
        assertEquals(0.0, r.valorExtras, 0.0)
        assertEquals(0.0, r.adicionalNoturno, 0.0)
    }

    @Test
    fun `sem versao de jornada falha em pt-BR`() = runTest {
        preparar(versao = null)
        val r = useCase(1L, data, 60, 0)
        assertTrue(r.isFailure)
        assertEquals("Não há versão de jornada vigente nesta data para simular o pagamento.", r.fraseDaFalha())
    }

    @Test
    fun `arredondamento a centavos e HALF_UP e so de apresentacao`() {
        assertEquals(0.01, SimulacaoPagamento.arredondarCentavos(0.005), 0.0)
        assertEquals(159.75, SimulacaoPagamento.arredondarCentavos(159.7499999), 0.0)
        assertEquals(1.24, SimulacaoPagamento.arredondarCentavos(1.235), 0.0)
    }

    @Test
    fun `meio_centavo_exato_arredonda_para_cima_em_BigDecimal`() = runTest {
        // 1500 ÷ 220 × 1,5 × 99/60 = 16,875 exato; em Double dava 16,874999999999996 (-> 16,87).
        preparar(salarioDoCargo = 1500.0, versao = versao(divisor = 220, he = 50))
        val r = useCase(1L, data, minutosExtrasPagos = 99, minutosNoturnosConvertidos = 0).getOrThrow()
        assertEquals(java.math.BigDecimal("16.88"), r.valorExtrasCentavos)
        assertEquals(java.math.BigDecimal("0.00"), r.adicionalNoturnoCentavos)
        assertEquals(java.math.BigDecimal("16.88"), r.totalCentavos)
    }

    @Test
    fun `centavos_dos_valores_do_exemplo`() = runTest {
        preparar()
        val r = useCase(1L, data, 213, 175).getOrThrow()
        assertEquals(java.math.BigDecimal("159.75"), r.valorExtrasCentavos)
        assertEquals(java.math.BigDecimal("17.50"), r.adicionalNoturnoCentavos)
        assertEquals(java.math.BigDecimal("177.25"), r.totalCentavos)
    }

    @Test
    fun `total e a soma das parcelas arredondadas e nao o arredondamento da soma exata`() = runTest {
        // Salário 1,00, divisor 400: extras 64 min = 0,004 exato; noturno 480 min = 0,004 exato. Soma exata 0,008 (0,01),
        // mas a tela mostra cada parcela arredondada (0,00 + 0,00), então o total exibido é 0,00.
        preparar(salarioDoCargo = 1.0, versao = versao(divisor = 400, he = 50, noturno = 20))
        val r = useCase(1L, data, minutosExtrasPagos = 64, minutosNoturnosConvertidos = 480).getOrThrow()
        assertEquals(0, java.math.BigDecimal("0.004").compareTo(r.valorExtrasExato))
        assertEquals(0, java.math.BigDecimal("0.004").compareTo(r.adicionalNoturnoExato))
        assertEquals(java.math.BigDecimal("0.00"), r.valorExtrasCentavos)
        assertEquals(java.math.BigDecimal("0.00"), r.adicionalNoturnoCentavos)
        assertEquals(java.math.BigDecimal("0.00"), r.totalCentavos)
    }

    @Test
    fun `um pouco abaixo de 16 875 arredonda para 16 87`() = runTest {
        // 1499,9999 ÷ 220 × 1,5 × 99/60 = 16,87499888...
        preparar(salarioDoCargo = 1499.9999, versao = versao(divisor = 220, he = 50))
        val r = useCase(1L, data, minutosExtrasPagos = 99, minutosNoturnosConvertidos = 0).getOrThrow()
        assertEquals(java.math.BigDecimal("16.87"), r.valorExtrasCentavos)
    }

    @Test
    fun `meio centavo exato do adicional noturno arredonda para cima`() = runTest {
        // Salário 1,00 ÷ 200 × 0,20 × 300/60 = 0,005 exato.
        preparar(salarioDoCargo = 1.0, versao = versao(divisor = 200, he = 50, noturno = 20))
        val r = useCase(1L, data, minutosExtrasPagos = 0, minutosNoturnosConvertidos = 300).getOrThrow()
        assertEquals(0, java.math.BigDecimal("0.005").compareTo(r.adicionalNoturnoExato))
        assertEquals(java.math.BigDecimal("0.01"), r.adicionalNoturnoCentavos)
    }

    @Test
    fun `6000 sobre 220 dobrado por 2h em centavos`() = runTest {
        preparar(versao = versao(divisor = 220, he = 100, noturno = 25))
        val r = useCase(1L, data, minutosExtrasPagos = 120, minutosNoturnosConvertidos = 60).getOrThrow()
        // 27,2727... × 2 × 2h = 109,0909...; 27,2727... × 0,25 × 1h = 6,8181...
        assertEquals(java.math.BigDecimal("109.09"), r.valorExtrasCentavos)
        assertEquals(java.math.BigDecimal("6.82"), r.adicionalNoturnoCentavos)
        assertEquals(java.math.BigDecimal("115.91"), r.totalCentavos)
    }

    @Test
    fun `salario informado infinito falha`() = runTest {
        preparar()
        assertTrue(useCase(1L, data, 60, 0, salarioInformado = Double.POSITIVE_INFINITY).isFailure)
        assertTrue(useCase(1L, data, 60, 0, salarioInformado = Double.NEGATIVE_INFINITY).isFailure)
    }

    @Test
    fun `salario do cargo zero negativo NaN ou infinito pede o salario`() = runTest {
        listOf(0.0, -10.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { invalido ->
            preparar(salarioDoCargo = invalido)
            val e = useCase(1L, data, 60, 0).exceptionOrNull()
            assertTrue("salário $invalido", e!!.pedeSalario())
            assertEquals("Informe o salário para simular: o salário do cargo está zerado.", e.fraseDaFalha())
        }
    }

    @Test
    fun `divisor zero ou negativo falha em pt-BR`() = runTest {
        listOf(0, -5).forEach { d ->
            preparar(versao = versao(divisor = d))
            val e = useCase(1L, data, 60, 0).exceptionOrNull()
            assertTrue(e is FalhaDominio)
            assertEquals("O divisor da hora mensal da jornada deve ser maior que zero.", e!!.fraseDaFalha())
        }
    }

    @Test
    fun `adicional percentual negativo falha com mensagem especifica`() = runTest {
        preparar(versao = versao(he = -10))
        val e1 = useCase(1L, data, 60, 0).exceptionOrNull()
        assertTrue(e1 is FalhaDominio)
        assertTrue(e1!!.fraseDaFalha()!!.contains("não podem ser negativos"))
        preparar(versao = versao(noturno = -1))
        assertTrue(useCase(1L, data, 60, 60).fraseDaFalha()!!.contains("não podem ser negativos"))
    }

    @Test
    fun `excecao inesperada vira falha generica com a causa`() = runTest {
        val causa = RuntimeException("falha no banco")
        coEvery { salario.invoke(1L, any()) } throws causa
        val e = useCase(1L, data, 60, 0).exceptionOrNull()
        assertTrue(e is FalhaDominio)
        assertEquals(causa, e!!.cause)
        assertEquals("Não foi possível simular o pagamento.", e.fraseDaFalha())
    }

    @Test
    fun `cancelamento e relancado e nao vira falha`() = runTest {
        coEvery { salario.invoke(1L, any()) } throws kotlinx.coroutines.CancellationException("cancelado")
        try {
            useCase(1L, data, 60, 0)
            org.junit.Assert.fail("deveria relançar")
        } catch (e: kotlinx.coroutines.CancellationException) {
            assertEquals("cancelado", e.message)
        }
    }
}
