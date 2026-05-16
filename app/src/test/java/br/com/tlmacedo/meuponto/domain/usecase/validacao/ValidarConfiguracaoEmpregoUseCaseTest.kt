package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidarConfiguracaoEmpregoUseCaseTest {

    private val useCase = ValidarConfiguracaoEmpregoUseCase()

    @Test
    fun `deve retornar Valido para qualquer configuracao`() {
        val configuracao = ConfiguracaoEmprego(empregoId = 1L)
        val resultado = useCase(configuracao)
        assertTrue(resultado is ValidarConfiguracaoEmpregoUseCase.ResultadoValidacao.Valido)
        assertTrue(resultado.isValido)
    }

    @Test
    fun `deve retornar Valido para configuracao com valores customizados`() {
        val configuracao = ConfiguracaoEmprego(
            empregoId = 2L,
            habilitarNsr = true
        )
        val resultado = useCase(configuracao)
        assertTrue(resultado is ValidarConfiguracaoEmpregoUseCase.ResultadoValidacao.Valido)
    }
}
