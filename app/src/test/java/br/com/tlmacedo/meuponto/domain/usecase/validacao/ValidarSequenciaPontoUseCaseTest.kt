package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.Ponto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ValidarSequenciaPontoUseCaseTest {

    private val useCase = ValidarSequenciaPontoUseCase()
    private val data = LocalDate.of(2026, 5, 5)

    private fun ponto(id: Long, hora: String): Ponto = Ponto(
        id = id,
        empregoId = 1L,
        dataHora = LocalDateTime.of(data, LocalTime.parse(hora)),
        horaConsiderada = LocalTime.parse(hora)
    )

    @Test
    fun `deve retornar SemRegistros quando lista e vazia`() {
        val resultado = useCase(emptyList())
        assertEquals(ValidarSequenciaPontoUseCase.ResultadoValidacaoSequencia.SemRegistros, resultado)
    }

    @Test
    fun `deve retornar Valida para um registro`() {
        val resultado = useCase(listOf(ponto(1, "08:00")))
        assertEquals(ValidarSequenciaPontoUseCase.ResultadoValidacaoSequencia.Valida, resultado)
    }

    @Test
    fun `deve retornar Valida para dois registros`() {
        val resultado = useCase(listOf(ponto(1, "08:00"), ponto(2, "12:00")))
        assertEquals(ValidarSequenciaPontoUseCase.ResultadoValidacaoSequencia.Valida, resultado)
    }

    @Test
    fun `deve retornar Valida quando lista tem exatamente MAX_PONTOS registros`() {
        val pontos = (1..10).map { ponto(it.toLong(), "%02d:00".format(it + 6)) }
        val resultado = useCase(pontos)
        assertEquals(ValidarSequenciaPontoUseCase.ResultadoValidacaoSequencia.Valida, resultado)
    }

    @Test
    fun `deve retornar QuantidadeExcedida quando lista ultrapassa MAX_PONTOS`() {
        val pontos = (1..11).map { ponto(it.toLong(), "%02d:00".format((it % 24))) }
        val resultado = useCase(pontos)
        assertEquals(
            ValidarSequenciaPontoUseCase.ResultadoValidacaoSequencia.QuantidadeExcedida,
            resultado
        )
    }
}
