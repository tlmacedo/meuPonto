package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import io.mockk.any
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ObterEmpregoAtivoUseCaseTest {

    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var empregoRepository: EmpregoRepository
    private lateinit var useCase: ObterEmpregoAtivoUseCase

    @Before
    fun setup() {
        preferenciasRepository = mockk(relaxed = true)
        empregoRepository = mockk(relaxed = true)

        useCase = ObterEmpregoAtivoUseCase(
            preferenciasRepository = preferenciasRepository,
            empregoRepository = empregoRepository
        )
    }

    @Test
    fun `deve usar emprego selecionado quando existem multiplos empregos ativos`() = runTest {
        val empregoSelecionado = emprego(id = 2L, nome = "Empresa B")
        val outroEmpregoAtivo = emprego(id = 1L, nome = "Empresa A")

        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns empregoSelecionado.id
        coEvery { empregoRepository.buscarPorId(empregoSelecionado.id) } returns empregoSelecionado
        coEvery { empregoRepository.buscarAtivos() } returns listOf(outroEmpregoAtivo, empregoSelecionado)

        val resultado = useCase()

        assertTrue(resultado is ObterEmpregoAtivoUseCase.Resultado.Sucesso)
        assertEquals(empregoSelecionado, (resultado as ObterEmpregoAtivoUseCase.Resultado.Sucesso).emprego)

        coVerify(exactly = 0) {
            preferenciasRepository.definirEmpregoAtivoId(any())
        }
    }

    @Test
    fun `deve fazer fallback para primeiro emprego ativo quando preferencia estiver vazia`() = runTest {
        val primeiroAtivo = emprego(id = 1L, nome = "Empresa A")
        val segundoAtivo = emprego(id = 2L, nome = "Empresa B")

        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns null
        coEvery { empregoRepository.buscarAtivos() } returns listOf(primeiroAtivo, segundoAtivo)

        val resultado = useCase()

        assertTrue(resultado is ObterEmpregoAtivoUseCase.Resultado.Sucesso)
        assertEquals(primeiroAtivo, (resultado as ObterEmpregoAtivoUseCase.Resultado.Sucesso).emprego)

        coVerify(exactly = 1) {
            preferenciasRepository.definirEmpregoAtivoId(primeiroAtivo.id)
        }
    }

    @Test
    fun `deve fazer fallback quando emprego selecionado nao existir mais`() = runTest {
        val primeiroAtivo = emprego(id = 10L, nome = "Empresa Atual")

        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns 99L
        coEvery { empregoRepository.buscarPorId(99L) } returns null
        coEvery { empregoRepository.buscarAtivos() } returns listOf(primeiroAtivo)

        val resultado = useCase()

        assertTrue(resultado is ObterEmpregoAtivoUseCase.Resultado.Sucesso)
        assertEquals(primeiroAtivo, (resultado as ObterEmpregoAtivoUseCase.Resultado.Sucesso).emprego)

        coVerify(exactly = 1) {
            preferenciasRepository.definirEmpregoAtivoId(primeiroAtivo.id)
        }
    }

    @Test
    fun `deve fazer fallback quando emprego selecionado estiver inativo ou arquivado`() = runTest {
        val empregoInativo = emprego(id = 2L, nome = "Empresa Inativa", ativo = false)
        val primeiroAtivo = emprego(id = 1L, nome = "Empresa Ativa")

        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns empregoInativo.id
        coEvery { empregoRepository.buscarPorId(empregoInativo.id) } returns empregoInativo
        coEvery { empregoRepository.buscarAtivos() } returns listOf(primeiroAtivo)

        val resultado = useCase()

        assertTrue(resultado is ObterEmpregoAtivoUseCase.Resultado.Sucesso)
        assertEquals(primeiroAtivo, (resultado as ObterEmpregoAtivoUseCase.Resultado.Sucesso).emprego)

        coVerify(exactly = 1) {
            preferenciasRepository.definirEmpregoAtivoId(primeiroAtivo.id)
        }
    }

    @Test
    fun `deve retornar nenhum emprego cadastrado quando nao houver emprego visivel`() = runTest {
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns null
        coEvery { empregoRepository.buscarAtivos() } returns emptyList()

        val resultado = useCase()

        assertTrue(resultado is ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado)
    }

    @Test
    fun `observar deve emitir emprego selecionado quando id de preferencia existir`() = runTest {
        val selecionado = emprego(id = 2L, nome = "Empresa B")

        every { preferenciasRepository.observarEmpregoAtivoId() } returns flowOf(selecionado.id)
        every { empregoRepository.observarPorId(selecionado.id) } returns flowOf(selecionado)

        val resultado = useCase.observar().first()

        assertEquals(selecionado, resultado)
    }

    @Test
    fun `observar deve emitir null quando emprego selecionado estiver invisivel`() = runTest {
        val arquivado = emprego(id = 2L, nome = "Empresa Arquivada", arquivado = true)

        every { preferenciasRepository.observarEmpregoAtivoId() } returns flowOf(arquivado.id)
        every { empregoRepository.observarPorId(arquivado.id) } returns flowOf(arquivado)

        val resultado = useCase.observar().first()

        assertNull(resultado)
    }

    @Test
    fun `observar deve usar primeiro emprego ativo quando nao houver selecao`() = runTest {
        val primeiroAtivo = emprego(id = 1L, nome = "Empresa A")
        val segundoAtivo = emprego(id = 2L, nome = "Empresa B")

        every { preferenciasRepository.observarEmpregoAtivoId() } returns flowOf(null)
        every { empregoRepository.observarAtivos() } returns flowOf(listOf(primeiroAtivo, segundoAtivo))

        val resultado = useCase.observar().first()

        assertEquals(primeiroAtivo, resultado)
    }

    private fun emprego(
        id: Long,
        nome: String,
        ativo: Boolean = true,
        arquivado: Boolean = false
    ): Emprego = Emprego(
        id = id,
        nome = nome,
        ativo = ativo,
        arquivado = arquivado
    )
}
