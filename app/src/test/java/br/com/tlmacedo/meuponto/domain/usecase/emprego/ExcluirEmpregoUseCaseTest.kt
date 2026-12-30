package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.texto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ExcluirEmpregoUseCaseTest {

    private lateinit var useCase: ExcluirEmpregoUseCase
    private val empregoRepository: EmpregoRepository = mockk()
    private val pontoRepository: PontoRepository = mockk()
    private val preferenciasRepository: br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository =
        mockk(relaxed = true)

    @Before
    fun setup() {
        useCase = ExcluirEmpregoUseCase(
            empregoRepository = empregoRepository,
            pontoRepository = pontoRepository,
            preferenciasRepository = preferenciasRepository
        )
    }

    @Test
    fun `deve retornar Sucesso quando emprego for excluido com sucesso`() = runTest {
        val emprego = criarEmprego(id = 1L)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { empregoRepository.excluir(emprego) } just runs

        val resultado = useCase(1L)

        assertTrue(resultado is ExcluirEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { empregoRepository.excluir(emprego) }
    }

    @Test
    fun `deve retornar NaoEncontrado quando emprego nao existir`() = runTest {
        coEvery { empregoRepository.buscarPorId(99L) } returns null

        val resultado = useCase(99L)

        assertTrue(resultado is ExcluirEmpregoUseCase.Resultado.NaoEncontrado)
        assertEquals(99L, (resultado as ExcluirEmpregoUseCase.Resultado.NaoEncontrado).empregoId)
        coVerify(exactly = 0) { empregoRepository.excluir(any()) }
    }

    @Test
    fun `deve retornar Erro quando repositorio lancar excecao`() = runTest {
        val emprego = criarEmprego(id = 2L)

        coEvery { empregoRepository.buscarPorId(2L) } returns emprego
        coEvery { empregoRepository.excluir(emprego) } throws RuntimeException("Falha de banco")

        val resultado = useCase(2L)

        assertTrue(resultado is ExcluirEmpregoUseCase.Resultado.Erro)
        assertEquals(
            TextoEmprego.EXCLUIR_FALHOU.texto("Falha de banco"),
            (resultado as ExcluirEmpregoUseCase.Resultado.Erro).texto
        )
    }

    private fun criarEmprego(id: Long, nome: String = "Empresa Teste"): Emprego =
        Emprego(id = id, nome = nome)
}
