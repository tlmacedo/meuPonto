package br.com.tlmacedo.meuponto.domain.usecase.cargo

import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.repository.HistoricoCargoRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ObterSalarioVigenteUseCaseTest {

    private val repo = mockk<HistoricoCargoRepository>()
    private val useCase = ObterSalarioVigenteUseCase(repo)
    private val empregoId = 1L

    private fun cargo(id: Long, inicio: LocalDate, fim: LocalDate?, salario: Double) =
        HistoricoCargo(
            id = id, empregoId = empregoId, funcao = "Cargo $id",
            salarioInicial = salario, dataInicio = inicio, dataFim = fim
        )

    private fun ajuste(
        id: Long, cargoId: Long, data: LocalDate, valor: Double,
        tipo: TipoAjusteSalarial = TipoAjusteSalarial.AJUSTE
    ) = AjusteSalarial(
        id = id, historicoCargoId = cargoId, dataAjuste = data, novoSalario = valor, tipo = tipo
    )

    private val pleno = cargo(1, LocalDate.of(2024, 1, 1), LocalDate.of(2025, 12, 31), 6000.0)
    private val senior = cargo(2, LocalDate.of(2026, 1, 1), null, 8000.0)

    private fun prepararRepositorio() {
        every { repo.listarPorEmprego(empregoId) } returns flowOf(listOf(pleno, senior))
        every { repo.listarAjustes(1L) } returns flowOf(
            listOf(ajuste(1, 1, LocalDate.of(2025, 6, 1), 6500.0))
        )
        every { repo.listarAjustes(2L) } returns flowOf(
            listOf(
                ajuste(2, 2, LocalDate.of(2026, 5, 1), 8500.0),
                ajuste(3, 2, LocalDate.of(2026, 7, 1), 700.0, TipoAjusteSalarial.PREMIACAO)
            )
        )
    }

    @Test
    fun `troca de cargo usa o cargo vigente na data`() = runTest {
        prepararRepositorio()
        assertEquals(6500.0, useCase(empregoId, LocalDate.of(2025, 12, 31))!!, 0.0)
        assertEquals(8000.0, useCase(empregoId, LocalDate.of(2026, 1, 1))!!, 0.0)
    }

    @Test
    fun `vários ajustes e premiacao ignorada`() = runTest {
        prepararRepositorio()
        assertEquals(8000.0, useCase(empregoId, LocalDate.of(2026, 4, 30))!!, 0.0)
        assertEquals(8500.0, useCase(empregoId, LocalDate.of(2026, 5, 1))!!, 0.0)
        assertEquals(8500.0, useCase(empregoId, LocalDate.of(2026, 10, 17))!!, 0.0)
    }

    @Test
    fun `antes do primeiro cargo devolve nulo`() = runTest {
        prepararRepositorio()
        assertNull(useCase(empregoId, LocalDate.of(2023, 12, 31)))
    }

    @Test
    fun `sem nenhum cargo devolve nulo`() = runTest {
        every { repo.listarPorEmprego(empregoId) } returns flowOf(emptyList())
        assertNull(useCase(empregoId, LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun `cargos sobrepostos usam o de inicio mais recente`() = runTest {
        val a = cargo(1, LocalDate.of(2026, 1, 1), null, 5000.0)
        val b = cargo(2, LocalDate.of(2026, 3, 1), null, 7000.0)
        every { repo.listarPorEmprego(empregoId) } returns flowOf(listOf(a, b))
        every { repo.listarAjustes(any()) } returns flowOf(emptyList())
        assertEquals(7000.0, useCase(empregoId, LocalDate.of(2026, 4, 1))!!, 0.0)
        assertEquals(5000.0, useCase(empregoId, LocalDate.of(2026, 2, 1))!!, 0.0)
    }
}
