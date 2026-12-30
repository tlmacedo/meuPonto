package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.texto.texto
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ObterEmpregoComConfiguracaoUseCaseTest {

    private lateinit var useCase: ObterEmpregoComConfiguracaoUseCase
    private val empregoRepository: EmpregoRepository = mockk()
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository = mockk()

    @Before
    fun setup() {
        useCase = ObterEmpregoComConfiguracaoUseCase(
            empregoRepository = empregoRepository,
            configuracaoEmpregoRepository = configuracaoEmpregoRepository
        )
    }

    @Test
    fun `deve retornar Sucesso com emprego e configuracao existentes`() = runTest {
        val emprego = criarEmprego(id = 1L)
        val configuracao = ConfiguracaoEmprego(id = 10L, empregoId = 1L, habilitarNsr = true)

        coEvery { empregoRepository.buscarPorId(1L) } returns emprego
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(1L) } returns configuracao

        val resultado = useCase(1L)

        assertTrue(resultado is ObterEmpregoComConfiguracaoUseCase.Resultado.Sucesso)
        val sucesso = resultado as ObterEmpregoComConfiguracaoUseCase.Resultado.Sucesso
        assertEquals(emprego, sucesso.emprego)
        assertEquals(configuracao, sucesso.configuracao)
    }

    @Test
    fun `deve retornar NaoEncontrado quando emprego nao existir`() = runTest {
        coEvery { empregoRepository.buscarPorId(99L) } returns null

        val resultado = useCase(99L)

        assertTrue(resultado is ObterEmpregoComConfiguracaoUseCase.Resultado.NaoEncontrado)
    }

    @Test
    fun `deve retornar configuracao padrao quando nao existir configuracao`() = runTest {
        val emprego = criarEmprego(id = 2L)

        coEvery { empregoRepository.buscarPorId(2L) } returns emprego
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(2L) } returns null

        val resultado = useCase(2L)

        assertTrue(resultado is ObterEmpregoComConfiguracaoUseCase.Resultado.Sucesso)
        val sucesso = resultado as ObterEmpregoComConfiguracaoUseCase.Resultado.Sucesso
        assertEquals(emprego, sucesso.emprego)
        assertEquals(2L, sucesso.configuracao.empregoId)
    }

    @Test
    fun `deve retornar Erro quando repositorio lancar excecao`() = runTest {
        coEvery { empregoRepository.buscarPorId(1L) } throws RuntimeException("Erro de banco")

        val resultado = useCase(1L)

        assertTrue(resultado is ObterEmpregoComConfiguracaoUseCase.Resultado.Erro)
        assertEquals(
            TextoEmprego.OBTER_FALHOU.texto("Erro de banco"),
            (resultado as ObterEmpregoComConfiguracaoUseCase.Resultado.Erro).texto
        )
    }

    private fun criarEmprego(id: Long): Emprego = Emprego(id = id, nome = "Empresa $id")
}
