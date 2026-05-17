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

class ArquivarEmpregoUseCaseTest {

    private lateinit var useCase: ArquivarEmpregoUseCase
    private val empregoRepository: EmpregoRepository = mockk()
    private val preferenciasRepository: PreferenciasRepository = mockk()

    @Before
    fun setup() {
        useCase = ArquivarEmpregoUseCase(
            empregoRepository = empregoRepository,
            preferenciasRepository = preferenciasRepository
        )
    }

    @Test
    fun `deve retornar Sucesso ao arquivar emprego com outros disponiveis`() = runTest {
        val emprego = criarEmprego(id = 1L, ativo = true, arquivado = false)
        val outro = criarEmprego(id = 2L, ativo = true, arquivado = false)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { empregoRepository.contarTodos() } returns 2
        coEvery { empregoRepository.contarAtivos() } returns 2
        coEvery { empregoRepository.arquivar(1L) } just runs
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns 2L
        coEvery { empregoRepository.buscarAtivos() } returns listOf(outro)

        val resultado = useCase(1L)

        assertTrue(resultado is ArquivarEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { empregoRepository.arquivar(1L) }
    }

    @Test
    fun `deve retornar NaoEncontrado quando emprego nao existir`() = runTest {
        coEvery { empregoRepository.buscarPorId(99L) } returns null

        val resultado = useCase(99L)

        assertTrue(resultado is ArquivarEmpregoUseCase.Resultado.NaoEncontrado)
        coVerify(exactly = 0) { empregoRepository.arquivar(any()) }
    }

    @Test
    fun `deve retornar UltimoEmprego quando for o unico nao arquivado`() = runTest {
        val emprego = criarEmprego(id = 1L, ativo = true, arquivado = false)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { empregoRepository.contarTodos() } returns 1
        coEvery { empregoRepository.contarAtivos() } returns 1

        val resultado = useCase(1L)

        assertTrue(resultado is ArquivarEmpregoUseCase.Resultado.UltimoEmprego)
        coVerify(exactly = 0) { empregoRepository.arquivar(any()) }
    }

    @Test
    fun `deve trocar emprego ativo quando arquivar o emprego selecionado`() = runTest {
        val empregoAlvo = criarEmprego(id = 1L, ativo = true, arquivado = false)
        val outroEmprego = criarEmprego(id = 2L, ativo = true, arquivado = false)

        coEvery { empregoRepository.buscarPorId(1L) } returns empregoAlvo
        coEvery { empregoRepository.contarTodos() } returns 3
        coEvery { empregoRepository.contarAtivos() } returns 2
        coEvery { empregoRepository.arquivar(1L) } just runs
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns 1L
        coEvery { empregoRepository.buscarAtivos() } returns listOf(outroEmprego)
        coEvery { preferenciasRepository.definirEmpregoAtivoId(2L) } just runs

        val resultado = useCase(1L)

        assertTrue(resultado is ArquivarEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { preferenciasRepository.definirEmpregoAtivoId(2L) }
    }

    @Test
    fun `deve limpar emprego ativo quando nao houver outros ativos apos arquivar`() = runTest {
        val emprego = criarEmprego(id = 1L, ativo = true, arquivado = false)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { empregoRepository.contarTodos() } returns 3
        coEvery { empregoRepository.contarAtivos() } returns 2
        coEvery { empregoRepository.arquivar(1L) } just runs
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns 1L
        coEvery { empregoRepository.buscarAtivos() } returns emptyList()
        coEvery { preferenciasRepository.limparEmpregoAtivo() } just runs

        val resultado = useCase(1L)

        assertTrue(resultado is ArquivarEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { preferenciasRepository.limparEmpregoAtivo() }
    }

    @Test
    fun `deve retornar Erro quando repositorio lancar excecao`() = runTest {
        val emprego = criarEmprego(id = 1L)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { empregoRepository.contarTodos() } throws RuntimeException("Erro de banco")

        val resultado = useCase(1L)

        assertTrue(resultado is ArquivarEmpregoUseCase.Resultado.Erro)
    }

    @Test
    fun `deve desarquivar emprego existente`() = runTest {
        val emprego = criarEmprego(id = 1L, arquivado = true)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { empregoRepository.desarquivar(1L) } just runs

        val resultado = useCase.desarquivar(1L)

        assertTrue(resultado is ArquivarEmpregoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { empregoRepository.desarquivar(1L) }
    }

    @Test
    fun `deve retornar NaoEncontrado ao desarquivar emprego inexistente`() = runTest {
        coEvery { empregoRepository.buscarPorId(99L) } returns null

        val resultado = useCase.desarquivar(99L)

        assertTrue(resultado is ArquivarEmpregoUseCase.Resultado.NaoEncontrado)
        coVerify(exactly = 0) { empregoRepository.desarquivar(any()) }
    }

    private fun criarEmprego(
        id: Long,
        nome: String = "Empresa $id",
        ativo: Boolean = true,
        arquivado: Boolean = false
    ): Emprego = Emprego(id = id, nome = nome, ativo = ativo, arquivado = arquivado)
}
