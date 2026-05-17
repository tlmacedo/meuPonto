package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoDiaUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ListarEmpregosUseCaseTest {

    private lateinit var useCase: ListarEmpregosUseCase
    private val empregoRepository: EmpregoRepository = mockk()
    private val pontoRepository: PontoRepository = mockk()
    private val calcularSaldoDiaUseCase: CalcularSaldoDiaUseCase = mockk()

    @Before
    fun setup() {
        useCase = ListarEmpregosUseCase(
            empregoRepository = empregoRepository,
            pontoRepository = pontoRepository,
            calcularSaldoDiaUseCase = calcularSaldoDiaUseCase
        )
    }

    @Test
    fun `buscarAtivos deve retornar empregos ativos com total de pontos`() = runTest {
        val emprego1 = criarEmprego(id = 1L, nome = "Empresa A")
        val emprego2 = criarEmprego(id = 2L, nome = "Empresa B")

        coEvery { empregoRepository.buscarAtivos() } returns listOf(emprego1, emprego2)
        coEvery { pontoRepository.contarPorEmprego(1L) } returns 150
        coEvery { pontoRepository.contarPorEmprego(2L) } returns 80

        val resultado = useCase.buscarAtivos()

        assertEquals(2, resultado.size)
        assertEquals(150, resultado.find { it.emprego.id == 1L }?.totalPontos)
        assertEquals(80, resultado.find { it.emprego.id == 2L }?.totalPontos)
    }

    @Test
    fun `buscarAtivos deve retornar lista vazia quando nao houver empregos ativos`() = runTest {
        coEvery { empregoRepository.buscarAtivos() } returns emptyList()

        val resultado = useCase.buscarAtivos()

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `buscarAtivos deve retornar zero pontos para emprego sem pontos registrados`() = runTest {
        val emprego = criarEmprego(id = 1L)

        coEvery { empregoRepository.buscarAtivos() } returns listOf(emprego)
        coEvery { pontoRepository.contarPorEmprego(1L) } returns 0

        val resultado = useCase.buscarAtivos()

        assertEquals(1, resultado.size)
        assertEquals(0, resultado.first().totalPontos)
    }

    private fun criarEmprego(id: Long, nome: String = "Empresa $id"): Emprego =
        Emprego(id = id, nome = nome, ativo = true, arquivado = false)
}
