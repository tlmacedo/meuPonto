package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import io.mockk.any
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TrocarEmpregoAtivoUseCaseTest {

    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var empregoRepository: EmpregoRepository
    private lateinit var useCase: TrocarEmpregoAtivoUseCase

    @Before
    fun setup() {
        preferenciasRepository = mockk(relaxed = true)
        empregoRepository = mockk(relaxed = true)

        useCase = TrocarEmpregoAtivoUseCase(
            preferenciasRepository = preferenciasRepository,
            empregoRepository = empregoRepository
        )
    }

    @Test
    fun `deve selecionar emprego visivel sem desativar outros empregos ativos`() = runTest {
        val empregoSelecionado = emprego(id = 2L, nome = "Empresa B")

        coEvery { empregoRepository.buscarPorId(empregoSelecionado.id) } returns empregoSelecionado

        val resultado = useCase(empregoSelecionado.id)

        assertTrue(resultado is TrocarEmpregoAtivoUseCase.Resultado.Sucesso)
        assertEquals(empregoSelecionado, (resultado as TrocarEmpregoAtivoUseCase.Resultado.Sucesso).emprego)

        coVerify(exactly = 1) {
            preferenciasRepository.definirEmpregoAtivoId(empregoSelecionado.id)
        }

        coVerify(exactly = 0) {
            empregoRepository.atualizarStatus(any(), any())
        }
    }

    @Test
    fun `deve bloquear selecao de emprego inativo`() = runTest {
        val empregoInativo = emprego(id = 2L, nome = "Empresa Inativa", ativo = false)

        coEvery { empregoRepository.buscarPorId(empregoInativo.id) } returns empregoInativo

        val resultado = useCase(empregoInativo.id)

        assertTrue(resultado is TrocarEmpregoAtivoUseCase.Resultado.EmpregoIndisponivel)

        coVerify(exactly = 0) {
            preferenciasRepository.definirEmpregoAtivoId(any())
        }
    }

    @Test
    fun `deve bloquear selecao de emprego arquivado`() = runTest {
        val empregoArquivado = emprego(id = 3L, nome = "Empresa Arquivada", arquivado = true)

        coEvery { empregoRepository.buscarPorId(empregoArquivado.id) } returns empregoArquivado

        val resultado = useCase(empregoArquivado.id)

        assertTrue(resultado is TrocarEmpregoAtivoUseCase.Resultado.EmpregoIndisponivel)

        coVerify(exactly = 0) {
            preferenciasRepository.definirEmpregoAtivoId(any())
        }
    }

    @Test
    fun `deve retornar nao encontrado quando emprego nao existir`() = runTest {
        coEvery { empregoRepository.buscarPorId(99L) } returns null

        val resultado = useCase(99L)

        assertTrue(resultado is TrocarEmpregoAtivoUseCase.Resultado.NaoEncontrado)

        coVerify(exactly = 0) {
            preferenciasRepository.definirEmpregoAtivoId(any())
        }
    }

    @Test
    fun `deve trocar usando objeto emprego`() = runTest {
        val empregoSelecionado = emprego(id = 4L, nome = "Empresa D")

        coEvery { empregoRepository.buscarPorId(empregoSelecionado.id) } returns empregoSelecionado

        val resultado = useCase(empregoSelecionado)

        assertTrue(resultado is TrocarEmpregoAtivoUseCase.Resultado.Sucesso)

        coVerify(exactly = 1) {
            preferenciasRepository.definirEmpregoAtivoId(empregoSelecionado.id)
        }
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
