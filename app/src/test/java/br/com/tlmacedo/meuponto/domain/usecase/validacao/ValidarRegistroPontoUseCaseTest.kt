package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.Ponto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ValidarRegistroPontoUseCaseTest {

    private val useCase = ValidarRegistroPontoUseCase()
    private val data = LocalDate.of(2026, 5, 5)
    private val agora = LocalDateTime.now()

    private fun ponto(hora: LocalDateTime): Ponto = Ponto(
        empregoId = 1L,
        dataHora = hora,
        horaConsiderada = hora.toLocalTime()
    )

    @Test
    fun `deve retornar Valido para primeiro registro sem conflitos`() {
        val resultado = useCase(agora.minusHours(1), emptyList())
        assertTrue(resultado is ResultadoValidacao.Valido)
        assertEquals("Entrada", (resultado as ResultadoValidacao.Valido).tipoDescricao)
    }

    @Test
    fun `deve retornar Saida para segundo registro`() {
        val registros = listOf(ponto(agora.minusHours(8)))
        val resultado = useCase(agora.minusHours(1), registros)
        assertTrue(resultado is ResultadoValidacao.Valido)
        assertEquals("Saída", (resultado as ResultadoValidacao.Valido).tipoDescricao)
    }

    @Test
    fun `deve retornar Invalido quando ponto esta no futuro alem da tolerancia`() {
        val futuro = agora.plusMinutes(10)
        val resultado = useCase(futuro, emptyList())
        assertTrue(resultado is ResultadoValidacao.Invalido)
        assertTrue((resultado as ResultadoValidacao.Invalido).mensagem.contains("futuro"))
    }

    @Test
    fun `deve permitir ponto com ate 5 minutos no futuro`() {
        val futuroToleravel = agora.plusMinutes(4)
        val resultado = useCase(futuroToleravel, emptyList())
        assertTrue(resultado is ResultadoValidacao.Valido)
    }

    @Test
    fun `deve retornar Invalido quando intervalo minimo nao e respeitado`() {
        val registros = listOf(ponto(agora.minusMinutes(2)))
        val resultado = useCase(agora, registros, intervaloMinimoMinutos = 5)
        assertTrue(resultado is ResultadoValidacao.Invalido)
        assertTrue((resultado as ResultadoValidacao.Invalido).mensagem.contains("Intervalo"))
    }

    @Test
    fun `deve aceitar ponto quando intervalo minimo e respeitado`() {
        val registros = listOf(ponto(agora.minusMinutes(10)))
        val resultado = useCase(agora, registros, intervaloMinimoMinutos = 5)
        assertTrue(resultado is ResultadoValidacao.Valido)
    }

    @Test
    fun `deve retornar Invalido quando limite maximo de registros e atingido`() {
        val registros = (1..10).map { ponto(agora.minusHours(10 - it.toLong())) }
        val resultado = useCase(agora, registros)
        assertTrue(resultado is ResultadoValidacao.Invalido)
        assertTrue((resultado as ResultadoValidacao.Invalido).mensagem.contains("Limite"))
    }

    @Test
    fun `deve aceitar inserção retroativa valida`() {
        val entrada = agora.minusHours(8)
        val saida = agora.minusHours(1)
        val registros = listOf(ponto(entrada), ponto(saida))
        // Inserindo no início (antes da entrada)
        val resultado = useCase(agora.minusHours(9), registros, intervaloMinimoMinutos = 1)
        assertTrue(resultado is ResultadoValidacao.Valido)
    }
}
