package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ResultadoValidacaoDeclaracao
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ValidarDeclaracaoUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalTime

class ValidarDeclaracaoUseCaseTest {

    private lateinit var useCase: ValidarDeclaracaoUseCase

    @Before
    fun setup() {
        useCase = ValidarDeclaracaoUseCase()
    }

    @Test
    fun `deve retornar invalida quando horaInicio for nula`() {
        val resultado = useCase(
            horaInicio = null,
            horaFim = LocalTime.of(12, 0),
            jornadaPrevistaMinutos = 480
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Invalida)
        assertEquals(
            "Informe o horário inicial e final da declaração.",
            (resultado as ResultadoValidacaoDeclaracao.Invalida).mensagem
        )
    }

    @Test
    fun `deve retornar invalida quando horaFim for nula`() {
        val resultado = useCase(
            horaInicio = LocalTime.of(8, 0),
            horaFim = null,
            jornadaPrevistaMinutos = 480
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Invalida)
    }

    @Test
    fun `deve retornar invalida quando ambos horarios forem nulos`() {
        val resultado = useCase(
            horaInicio = null,
            horaFim = null,
            jornadaPrevistaMinutos = 480
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Invalida)
    }

    @Test
    fun `deve retornar invalida quando horaFim nao for maior que horaInicio`() {
        val resultado = useCase(
            horaInicio = LocalTime.of(12, 0),
            horaFim = LocalTime.of(12, 0),
            jornadaPrevistaMinutos = 480
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Invalida)
        assertEquals(
            "O horário final deve ser maior que o horário inicial.",
            (resultado as ResultadoValidacaoDeclaracao.Invalida).mensagem
        )
    }

    @Test
    fun `deve retornar invalida quando horaFim for anterior a horaInicio`() {
        val resultado = useCase(
            horaInicio = LocalTime.of(14, 0),
            horaFim = LocalTime.of(10, 0),
            jornadaPrevistaMinutos = 480
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Invalida)
        assertEquals(
            "O horário final deve ser maior que o horário inicial.",
            (resultado as ResultadoValidacaoDeclaracao.Invalida).mensagem
        )
    }

    @Test
    fun `deve retornar invalida quando duracao exceder jornada prevista`() {
        val resultado = useCase(
            horaInicio = LocalTime.of(8, 0),
            horaFim = LocalTime.of(17, 0), // 9h = 540 min
            jornadaPrevistaMinutos = 480 // 8h
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Invalida)
        assertEquals(
            "A declaração não pode exceder o tempo total da jornada.",
            (resultado as ResultadoValidacaoDeclaracao.Invalida).mensagem
        )
    }

    @Test
    fun `deve retornar valida quando declaracao for exatamente igual a jornada`() {
        val resultado = useCase(
            horaInicio = LocalTime.of(8, 0),
            horaFim = LocalTime.of(16, 0), // 8h = 480 min
            jornadaPrevistaMinutos = 480
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Valida)
    }

    @Test
    fun `deve retornar valida quando declaracao for menor que a jornada`() {
        val resultado = useCase(
            horaInicio = LocalTime.of(10, 0),
            horaFim = LocalTime.of(12, 0), // 2h = 120 min
            jornadaPrevistaMinutos = 480
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Valida)
    }

    @Test
    fun `deve retornar valida para declaracao de poucos minutos`() {
        val resultado = useCase(
            horaInicio = LocalTime.of(9, 0),
            horaFim = LocalTime.of(9, 30), // 30 min
            jornadaPrevistaMinutos = 480
        )

        assertTrue(resultado is ResultadoValidacaoDeclaracao.Valida)
    }
}
