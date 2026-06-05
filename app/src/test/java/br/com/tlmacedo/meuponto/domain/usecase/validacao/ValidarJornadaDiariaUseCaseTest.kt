package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.Ponto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes da validação de jornada diária.
 *
 * Regra protegida:
 * - soma turnos por pares de pontos: entrada/saída, entrada/saída;
 * - usa jornada máxima configurada em minutos;
 * - exceder o limite retorna JornadaExcedida com a diferença;
 * - igual ao limite ainda é válido;
 * - pontos insuficientes não geram validação de jornada.
 */
class ValidarJornadaDiariaUseCaseTest {

    private val useCase = ValidarJornadaDiariaUseCase()
    private val data = LocalDate.of(2026, 5, 5)

    private fun ponto(id: Long, hora: String, horaConsiderada: String = hora): Ponto {
        val localTime = LocalTime.parse(hora)
        val considerada = LocalTime.parse(horaConsiderada)
        return Ponto(
            id = id,
            empregoId = 1L,
            dataHora = LocalDateTime.of(data, localTime),
            horaConsiderada = considerada
        )
    }

    @Test
    fun `deve retornar JornadaExcedida quando total trabalhado ultrapassa jornada maxima`() {
        val resultado = useCase(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "19:30")
            ),
            jornadaMaximaMinutos = 600,
            intervaloMinimoMinutos = 60
        )

        assertTrue(resultado is ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.JornadaExcedida)
        assertEquals(
            30L,
            (resultado as ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.JornadaExcedida).minutosExcedidos
        )
    }

    @Test
    fun `deve ser valida quando total trabalhado e exatamente igual a jornada maxima`() {
        val resultado = useCase(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "19:00")
            ),
            jornadaMaximaMinutos = 600,
            intervaloMinimoMinutos = 60
        )

        assertEquals(ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.Valida, resultado)
    }

    @Test
    fun `deve respeitar jornada maxima customizada da versao de jornada`() {
        val resultado = useCase(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "18:15")
            ),
            jornadaMaximaMinutos = 540,
            intervaloMinimoMinutos = 60
        )

        assertTrue(resultado is ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.JornadaExcedida)
        assertEquals(
            15L,
            (resultado as ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.JornadaExcedida).minutosExcedidos
        )
    }

    @Test
    fun `deve retornar DadosInsuficientes quando ha menos de dois pontos`() {
        val resultado = useCase(
            pontos = listOf(ponto(1, "08:00")),
            jornadaMaximaMinutos = 600,
            intervaloMinimoMinutos = 60
        )

        assertEquals(
            ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.DadosInsuficientes,
            resultado
        )
    }

    @Test
    fun `deve validar multiplos turnos somando apenas pares entrada e saida`() {
        val resultado = useCase(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "10:00"),
                ponto(3, "10:30"),
                ponto(4, "12:30"),
                ponto(5, "13:30"),
                ponto(6, "20:00")
            ),
            jornadaMaximaMinutos = 600,
            intervaloMinimoMinutos = 60
        )

        assertTrue(resultado is ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.JornadaExcedida)
        assertEquals(
            30L,
            (resultado as ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.JornadaExcedida).minutosExcedidos
        )
    }

    @Test
    fun `deve usar hora considerada no calculo de jornada e intervalo`() {
        val resultado = useCase(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:05", horaConsiderada = "13:00"),
                ponto(4, "18:00")
            ),
            jornadaMaximaMinutos = 540,
            intervaloMinimoMinutos = 60
        )

        assertEquals(ValidarJornadaDiariaUseCase.ResultadoValidacaoJornada.Valida, resultado)
    }
}
