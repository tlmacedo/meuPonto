package br.com.tlmacedo.meuponto.domain.usecase.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidarLoginUseCaseTest {

    private val useCase = ValidarLoginUseCase()

    @Test
    fun `deve retornar Valido para email e senha corretos`() {
        val resultado = useCase("usuario@email.com", "senha123")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Valido)
        assertTrue(resultado.isValido)
    }

    @Test
    fun `deve retornar Invalido para email sem arroba`() {
        val resultado = useCase("usuarioemail.com", "senha123")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Invalido)
        assertNotNull((resultado as ValidarLoginUseCase.ResultadoValidacao.Invalido).emailErro)
    }

    @Test
    fun `deve retornar Invalido para email sem dominio`() {
        val resultado = useCase("usuario@", "senha123")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Invalido)
        assertNotNull((resultado as ValidarLoginUseCase.ResultadoValidacao.Invalido).emailErro)
    }

    @Test
    fun `deve retornar Invalido para senha com menos de 4 caracteres`() {
        val resultado = useCase("usuario@email.com", "123")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarLoginUseCase.ResultadoValidacao.Invalido
        assertNull(invalido.emailErro)
        assertNotNull(invalido.senhaErro)
    }

    @Test
    fun `deve aceitar senha com exatamente 4 caracteres`() {
        val resultado = useCase("usuario@email.com", "1234")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Valido)
    }

    @Test
    fun `deve retornar Invalido com ambos os erros quando email e senha sao invalidos`() {
        val resultado = useCase("emailinvalido", "123")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarLoginUseCase.ResultadoValidacao.Invalido
        assertNotNull(invalido.emailErro)
        assertNotNull(invalido.senhaErro)
        assertFalse(resultado.isValido)
    }

    @Test
    fun `deve aceitar email com subdominio`() {
        val resultado = useCase("user@mail.empresa.com.br", "senha123")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Valido)
    }

    @Test
    fun `deve retornar Invalido para email sem extensao de dominio`() {
        val resultado = useCase("usuario@email", "senha123")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Invalido)
    }

    @Test
    fun `deve retornar Invalido para email vazio`() {
        val resultado = useCase("", "senha123")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Invalido)
        assertNotNull((resultado as ValidarLoginUseCase.ResultadoValidacao.Invalido).emailErro)
    }

    @Test
    fun `deve retornar Invalido para senha vazia`() {
        val resultado = useCase("usuario@email.com", "")
        assertTrue(resultado is ValidarLoginUseCase.ResultadoValidacao.Invalido)
        assertNotNull((resultado as ValidarLoginUseCase.ResultadoValidacao.Invalido).senhaErro)
    }
}
