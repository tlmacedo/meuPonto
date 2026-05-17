package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DesativarEmpregoUseCaseTest {

    private lateinit var useCase: DesativarEmpregoUseCase
    private val empregoRepository: EmpregoRepository = mockk()
    private val preferenciasRepository: PreferenciasRepository = mockk()

    @Before
    fun setup() {
        useCase = DesativarEmpregoUseCase(
            empregoRepository = empregoRepository,
            preferenciasRepository = preferenciasRepository
        )
    }

    @Test
    fun `deve retornar Sucesso ao desativar emprego com outros ativos`() = runTest {
        val empregoAlvo = criarEmprego(id = 1L, ativo = true)
        val outroEmprego = criarEmprego(id = 2L, ativo = true)

        coEvery { empregoRepository.buscarPorId(1L) } returns empregoAlvo
        coEvery { empregoRepository.contarAtivos() } returns 2
        coEvery { empregoRepository.atualizarStatus(1L, false) } just runs
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns 2L // outro emprego é o ativo

        val resultado = useCase(1L)

        assertTrue(resultado is DesativarEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { empregoRepository.atualizarStatus(1L, false) }
    }

    @Test
    fun `deve retornar NaoEncontrado quando emprego nao existir`() = runTest {
        coEvery { empregoRepository.buscarPorId(99L) } returns null

        val resultado = useCase(99L)

        assertTrue(resultado is DesativarEmpregoUseCase.Resultado.NaoEncontrado)
        coVerify(exactly = 0) { empregoRepository.atualizarStatus(any(), any()) }
    }

    @Test
    fun `deve retornar UltimoEmpregoAtivo quando tentar desativar o unico ativo`() = runTest {
        val empregoUnico = criarEmprego(id = 1L, ativo = true)

        coEvery { empregoRepository.buscarPorId(1L) } returns empregoUnico
        coEvery { empregoRepository.contarAtivos() } returns 1

        val resultado = useCase(1L)

        assertTrue(resultado is DesativarEmpregoUseCase.Resultado.UltimoEmpregoAtivo)
        coVerify(exactly = 0) { empregoRepository.atualizarStatus(any(), any()) }
    }

    @Test
    fun `deve trocar emprego ativo quando desativar o emprego selecionado`() = runTest {
        val empregoAlvo = criarEmprego(id = 1L, ativo = true)
        val outroEmprego = criarEmprego(id = 2L, ativo = true)

        coEvery { empregoRepository.buscarPorId(1L) } returns empregoAlvo
        coEvery { empregoRepository.contarAtivos() } returns 2
        coEvery { empregoRepository.atualizarStatus(1L, false) } just runs
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns 1L // emprego 1 é o ativo
        coEvery { empregoRepository.buscarAtivos() } returns listOf(outroEmprego)
        coEvery { preferenciasRepository.definirEmpregoAtivoId(2L) } just runs

        val resultado = useCase(1L)

        assertTrue(resultado is DesativarEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { preferenciasRepository.definirEmpregoAtivoId(2L) }
    }

    @Test
    fun `deve limpar emprego ativo quando nao houver outros ativos`() = runTest {
        val empregoAlvo = criarEmprego(id = 1L, ativo = true)

        coEvery { empregoRepository.buscarPorId(1L) } returns empregoAlvo
        coEvery { empregoRepository.contarAtivos() } returns 2
        coEvery { empregoRepository.atualizarStatus(1L, false) } just runs
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns 1L
        coEvery { empregoRepository.buscarAtivos() } returns emptyList()
        coEvery { preferenciasRepository.limparEmpregoAtivo() } just runs

        val resultado = useCase(1L)

        assertTrue(resultado is DesativarEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { preferenciasRepository.limparEmpregoAtivo() }
    }

    @Test
    fun `deve retornar Erro quando repositorio lancar excecao`() = runTest {
        val emprego = criarEmprego(id = 1L)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { empregoRepository.contarAtivos() } throws RuntimeException("Erro de banco")

        val resultado = useCase(1L)

        assertTrue(resultado is DesativarEmpregoUseCase.Resultado.Erro)
    }

    @Test
    fun `deve reativar emprego existente`() = runTest {
        val emprego = criarEmprego(id = 1L, ativo = false)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { empregoRepository.atualizarStatus(1L, true) } just runs

        val resultado = useCase.reativar(1L)

        assertTrue(resultado is DesativarEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { empregoRepository.atualizarStatus(1L, true) }
    }

    @Test
    fun `deve retornar NaoEncontrado ao reativar emprego inexistente`() = runTest {
        coEvery { empregoRepository.buscarPorId(99L) } returns null

        val resultado = useCase.reativar(99L)

        assertTrue(resultado is DesativarEmpregoUseCase.Resultado.NaoEncontrado)
        coVerify(exactly = 0) { empregoRepository.atualizarStatus(any(), any()) }
    }

    private fun criarEmprego(id: Long, nome: String = "Empresa $id", ativo: Boolean = true): Emprego =
        Emprego(id = id, nome = nome, ativo = ativo)
}
