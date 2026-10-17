package br.com.tlmacedo.meuponto.domain.usecase.cargo

import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais.ItemCascata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalculosSalariaisTest {

    private val hoje = LocalDate.of(2026, 10, 17)

    private fun item(
        chave: Long,
        data: LocalDate,
        valor: Double?,
        percentual: Double? = null,
        tipo: TipoAjusteSalarial = TipoAjusteSalarial.AJUSTE
    ) = ItemCascata(chave, data, tipo, valor, percentual)

    private fun ajuste(
        id: Long,
        data: LocalDate,
        valor: Double,
        tipo: TipoAjusteSalarial = TipoAjusteSalarial.AJUSTE
    ) = AjusteSalarial(
        id = id,
        historicoCargoId = 1L,
        dataAjuste = data,
        novoSalario = valor,
        tipo = tipo
    )

    @Test
    fun `percentual para valor arredonda a centavos com meio para cima`() {
        assertEquals(5250.0, CalculosSalariais.valorPorPercentual(5000.0, 5.0), 0.0)
        assertEquals(5775.0, CalculosSalariais.valorPorPercentual(5250.0, 10.0), 0.0)
        // 1000,05 × 1,005 = 1005,05025 → 1005,05
        assertEquals(1005.05, CalculosSalariais.valorPorPercentual(1000.05, 0.5), 0.0)
        // 100,10 × 1,05 = 105,105 → meio para cima = 105,11
        assertEquals(105.11, CalculosSalariais.valorPorPercentual(100.10, 5.0), 0.0)
    }

    @Test
    fun `valor para percentual devolve percentual e permite voltar ao mesmo valor`() {
        val p = CalculosSalariais.percentualPorValor(5000.0, 5775.0)
        assertNotNull(p)
        assertEquals(15.5, p!!, 1e-6)
        assertEquals(5775.0, CalculosSalariais.valorPorPercentual(5000.0, p), 0.0)

        val q = CalculosSalariais.percentualPorValor(5000.0, 5250.37)
        assertEquals(5250.37, CalculosSalariais.valorPorPercentual(5000.0, q!!), 0.0)
    }

    @Test
    fun `valor para percentual com base zero ou negativa devolve nulo`() {
        assertNull(CalculosSalariais.percentualPorValor(0.0, 1000.0))
        assertNull(CalculosSalariais.percentualPorValor(-10.0, 1000.0))
    }

    @Test
    fun `conversao entre double e centavos nao perde centavos`() {
        assertEquals(525037L, CalculosSalariais.centavosDe(5250.37))
        assertEquals(1L, CalculosSalariais.centavosDe(0.01))
        assertEquals(5250.37, CalculosSalariais.paraDouble(525037L), 0.0)
    }

    @Test
    fun `base ignora premiacao e usa o ultimo valor que altera salario`() {
        val d1 = LocalDate.of(2026, 1, 1)
        val d2 = LocalDate.of(2026, 3, 1)
        val d3 = LocalDate.of(2026, 6, 1)
        val itens = listOf(
            item(0, d1, 5250.0, 5.0),
            item(1, d2, 1000.0, tipo = TipoAjusteSalarial.PREMIACAO),
            item(2, d3, 5775.0, 10.0)
        )
        assertEquals(5000.0, CalculosSalariais.baseAntesDe(5000.0, itens, 0), 0.0)
        assertEquals(5250.0, CalculosSalariais.baseAntesDe(5000.0, itens, 1), 0.0)
        assertEquals(5250.0, CalculosSalariais.baseAntesDe(5000.0, itens, 2), 0.0)
    }

    @Test
    fun `base ordena por data independente da posicao na lista`() {
        val itens = listOf(
            item(0, LocalDate.of(2026, 6, 1), 5775.0, 10.0),
            item(1, LocalDate.of(2026, 1, 1), 5250.0, 5.0)
        )
        assertEquals(5250.0, CalculosSalariais.baseAntesDe(5000.0, itens, 0), 0.0)
        assertEquals(5000.0, CalculosSalariais.baseAntesDe(5000.0, itens, 1), 0.0)
    }

    @Test
    fun `dois ajustes na mesma data mantem a ordem da lista`() {
        val d = LocalDate.of(2026, 1, 1)
        val itens = listOf(
            item(0, d, 5250.0, 5.0),
            item(1, d, 5775.0, 10.0)
        )
        assertEquals(5000.0, CalculosSalariais.baseAntesDe(5000.0, itens, 0), 0.0)
        assertEquals(5250.0, CalculosSalariais.baseAntesDe(5000.0, itens, 1), 0.0)
        assertTrue(CalculosSalariais.divergencias(5000.0, itens).isEmpty())
    }

    @Test
    fun `cascata coerente nao gera divergencia`() {
        val itens = listOf(
            item(0, LocalDate.of(2026, 1, 1), 5250.0, 5.0),
            item(1, LocalDate.of(2026, 6, 1), 5775.0, 10.0)
        )
        assertTrue(CalculosSalariais.divergencias(5000.0, itens).isEmpty())
    }

    @Test
    fun `editar o primeiro ajuste faz o seguinte divergir com esperado gravado e diferenca`() {
        val itens = listOf(
            item(0, LocalDate.of(2026, 1, 1), 5400.0, 8.0),
            item(1, LocalDate.of(2026, 6, 1), 5775.0, 10.0)
        )
        val resultado = CalculosSalariais.divergencias(5000.0, itens)

        assertEquals(setOf(1L), resultado.keys)
        val d = resultado.getValue(1L)
        assertEquals(5400.0, d.base, 0.0)
        assertEquals(10.0, d.percentual, 0.0)
        assertEquals(5940.0, d.esperado, 0.0)
        assertEquals(5775.0, d.gravado, 0.0)
        assertEquals(-165.0, d.diferenca, 0.0)
    }

    @Test
    fun `diferenca de ate um centavo e tolerada`() {
        val itens = listOf(item(0, LocalDate.of(2026, 1, 1), 5250.01, 5.0))
        assertTrue(CalculosSalariais.divergencias(5000.0, itens).isEmpty())

        val acima = listOf(item(0, LocalDate.of(2026, 1, 1), 5250.02, 5.0))
        assertEquals(setOf(0L), CalculosSalariais.divergencias(5000.0, acima).keys)
    }

    @Test
    fun `ajuste legado sem percentual e premiacao nunca divergem`() {
        val itens = listOf(
            item(0, LocalDate.of(2026, 1, 1), 9999.0, percentual = null),
            item(1, LocalDate.of(2026, 2, 1), 1000.0, percentual = 50.0, tipo = TipoAjusteSalarial.PREMIACAO)
        )
        assertTrue(CalculosSalariais.divergencias(5000.0, itens).isEmpty())
    }

    @Test
    fun `item sem valor e ignorado na cascata`() {
        val itens = listOf(
            item(0, LocalDate.of(2026, 1, 1), valor = null, percentual = 5.0),
            item(1, LocalDate.of(2026, 6, 1), 5500.0, 10.0)
        )
        assertTrue(CalculosSalariais.divergencias(5000.0, itens).isEmpty())
        assertEquals(5000.0, CalculosSalariais.baseAntesDe(5000.0, itens, 1), 0.0)
    }

    @Test
    fun `salario vigente usa o ultimo ajuste que altera salario ate a data`() {
        val ajustes = listOf(
            ajuste(1, LocalDate.of(2026, 1, 1), 5250.0),
            ajuste(2, LocalDate.of(2026, 3, 1), 800.0, TipoAjusteSalarial.PREMIACAO),
            ajuste(3, LocalDate.of(2026, 6, 1), 5775.0, TipoAjusteSalarial.DISSIDIO)
        )
        assertEquals(5000.0, CalculosSalariais.salarioVigente(5000.0, ajustes, LocalDate.of(2025, 12, 31)), 0.0)
        assertEquals(5250.0, CalculosSalariais.salarioVigente(5000.0, ajustes, LocalDate.of(2026, 1, 1)), 0.0)
        assertEquals(5250.0, CalculosSalariais.salarioVigente(5000.0, ajustes, LocalDate.of(2026, 5, 31)), 0.0)
        assertEquals(5775.0, CalculosSalariais.salarioVigente(5000.0, ajustes, LocalDate.of(2026, 6, 1)), 0.0)
    }

    @Test
    fun `salario vigente so com premiacao devolve o salario inicial`() {
        val ajustes = listOf(ajuste(1, LocalDate.of(2026, 1, 1), 800.0, TipoAjusteSalarial.PREMIACAO))
        assertEquals(5000.0, CalculosSalariais.salarioVigente(5000.0, ajustes, hoje), 0.0)
    }

    @Test
    fun `salario vigente na mesma data desempata pelo maior id`() {
        val d = LocalDate.of(2026, 1, 1)
        val ajustes = listOf(ajuste(1, d, 5250.0), ajuste(2, d, 5300.0))
        assertEquals(5300.0, CalculosSalariais.salarioVigente(5000.0, ajustes, d), 0.0)
    }

    @Test
    fun `salario do cargo encerrado usa a data de termino e nao hoje`() {
        val cargo = HistoricoCargo(
            id = 1, empregoId = 1, funcao = "Pleno", salarioInicial = 6000.0,
            dataInicio = LocalDate.of(2024, 1, 1),
            dataFim = LocalDate.of(2025, 12, 31)
        )
        val ajustes = listOf(
            ajuste(1, LocalDate.of(2025, 6, 1), 6500.0),
            // posterior ao fim do cargo (dado inconsistente): não pode valer
            ajuste(2, LocalDate.of(2026, 3, 1), 9999.0)
        )
        assertEquals(6500.0, CalculosSalariais.salarioVigenteDoCargo(cargo, ajustes, hoje), 0.0)
    }

    @Test
    fun `salario do cargo atual usa hoje`() {
        val cargo = HistoricoCargo(
            id = 1, empregoId = 1, funcao = "Sênior", salarioInicial = 8000.0,
            dataInicio = LocalDate.of(2026, 1, 1)
        )
        val ajustes = listOf(
            ajuste(1, LocalDate.of(2026, 5, 1), 8500.0),
            ajuste(2, LocalDate.of(2027, 1, 1), 9000.0)
        )
        assertEquals(8500.0, CalculosSalariais.salarioVigenteDoCargo(cargo, ajustes, hoje), 0.0)
    }
}
