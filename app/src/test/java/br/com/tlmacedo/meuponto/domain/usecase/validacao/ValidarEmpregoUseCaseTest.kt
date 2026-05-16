package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ValidarEmpregoUseCaseTest {

    private lateinit var empregoRepository: EmpregoRepository
    private lateinit var useCase: ValidarEmpregoUseCase

    @Before
    fun setup() {
        empregoRepository = mockk(relaxed = true)
        useCase = ValidarEmpregoUseCase(empregoRepository)
        coEvery { empregoRepository.buscarAtivos() } returns emptyList()
    }

    private fun emprego(id: Long = 0L, nome: String = "Empresa Teste") = Emprego(
        id = id,
        nome = nome
    )

    @Test
    fun `deve retornar Valido para nome correto sem duplicados`() = runTest {
        val resultado = useCase(emprego(nome = "Empresa ABC"))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Valido)
        assertTrue(resultado.isValido)
    }

    @Test
    fun `deve retornar Invalido para nome em branco`() = runTest {
        val resultado = useCase(emprego(nome = ""))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarEmpregoUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarEmpregoUseCase.ErroValidacao.NomeVazio })
    }

    @Test
    fun `deve retornar Invalido para nome com apenas espacos`() = runTest {
        val resultado = useCase(emprego(nome = "   "))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarEmpregoUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarEmpregoUseCase.ErroValidacao.NomeVazio })
    }

    @Test
    fun `deve retornar Invalido para nome com apenas 1 caractere`() = runTest {
        val resultado = useCase(emprego(nome = "A"))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarEmpregoUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarEmpregoUseCase.ErroValidacao.NomeMuitoCurto })
    }

    @Test
    fun `deve aceitar nome com exatamente 2 caracteres`() = runTest {
        val resultado = useCase(emprego(nome = "AB"))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Valido)
    }

    @Test
    fun `deve retornar Invalido para nome com mais de 100 caracteres`() = runTest {
        val nomeGrande = "A".repeat(101)
        val resultado = useCase(emprego(nome = nomeGrande))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarEmpregoUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarEmpregoUseCase.ErroValidacao.NomeMuitoLongo })
    }

    @Test
    fun `deve aceitar nome com exatamente 100 caracteres`() = runTest {
        val nomeExato = "A".repeat(100)
        val resultado = useCase(emprego(nome = nomeExato))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Valido)
    }

    @Test
    fun `deve retornar Invalido quando nome ja existe em outro emprego`() = runTest {
        val existente = emprego(id = 99L, nome = "Empresa Existente")
        coEvery { empregoRepository.buscarAtivos() } returns listOf(existente)

        val resultado = useCase(emprego(id = 0L, nome = "Empresa Existente"))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarEmpregoUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarEmpregoUseCase.ErroValidacao.NomeDuplicado })
    }

    @Test
    fun `deve permitir mesmo nome quando editando o proprio emprego`() = runTest {
        val existente = emprego(id = 1L, nome = "Empresa Existente")
        coEvery { empregoRepository.buscarAtivos() } returns listOf(existente)

        // Editando o mesmo emprego (mesmo id)
        val resultado = useCase(emprego(id = 1L, nome = "Empresa Existente"))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Valido)
    }

    @Test
    fun `deve ser case insensitive para verificar duplicatas`() = runTest {
        val existente = emprego(id = 99L, nome = "empresa abc")
        coEvery { empregoRepository.buscarAtivos() } returns listOf(existente)

        val resultado = useCase(emprego(id = 0L, nome = "EMPRESA ABC"))
        assertTrue(resultado is ValidarEmpregoUseCase.ResultadoValidacao.Invalido)
        assertFalse(resultado.isValido)
    }
}
