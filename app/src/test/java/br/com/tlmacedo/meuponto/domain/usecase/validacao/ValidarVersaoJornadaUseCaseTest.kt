package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.jornada.TextoJornada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ValidarVersaoJornadaUseCaseTest {

    private val useCase = ValidarVersaoJornadaUseCase()

    private fun versaoValida() = VersaoJornada(
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        jornadaMaximaDiariaMinutos = 600,
        intervaloMinimoInterjornadaMinutos = 660,
        diaInicioFechamentoRH = 1,
        bancoHorasHabilitado = false,
        cargaHorariaDiariaMinutos = 480,
        turnoMaximoMinutos = 360
    )

    @Test
    fun `deve retornar Valido para versao corretamente configurada`() {
        val resultado = useCase(versaoValida())
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Valido)
        assertTrue(resultado.isValido)
    }

    @Test
    fun `deve retornar Invalido quando jornada maxima e zero`() {
        val resultado = useCase(versaoValida().copy(jornadaMaximaDiariaMinutos = 0))
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.JornadaInvalida })
        assertFalse(resultado.isValido)
    }

    @Test
    fun `deve retornar Invalido quando jornada maxima excede 1440 minutos`() {
        val resultado = useCase(versaoValida().copy(jornadaMaximaDiariaMinutos = 1441))
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.JornadaInvalida })
    }

    @Test
    fun `deve retornar Invalido quando intervalo interjornada e negativo`() {
        val resultado = useCase(versaoValida().copy(intervaloMinimoInterjornadaMinutos = -1))
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.IntervaloInvalido })
    }

    @Test
    fun `deve aceitar intervalo interjornada igual a zero`() {
        val resultado = useCase(versaoValida().copy(intervaloMinimoInterjornadaMinutos = 0))
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Valido)
    }

    @Test
    fun `deve retornar Invalido quando dia inicio fechamento RH e maior que 28`() {
        val resultado = useCase(versaoValida().copy(diaInicioFechamentoRH = 29))
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.DiaInicioFechamentoInvalido })
    }

    @Test
    fun `deve retornar Invalido quando dia inicio fechamento RH e zero`() {
        val resultado = useCase(versaoValida().copy(diaInicioFechamentoRH = 0))
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.DiaInicioFechamentoInvalido })
    }

    @Test
    fun `deve retornar Invalido quando banco habilitado sem periodo configurado`() {
        val resultado = useCase(
            versaoValida().copy(
                bancoHorasHabilitado = true,
                periodoBancoSemanas = 0,
                periodoBancoMeses = 0,
                periodoBancoDias = 0,
                periodoBancoAnos = 0
            )
        )
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.PeriodoBancoInvalido })
    }

    @Test
    fun `deve ser valido quando banco desabilitado sem periodo`() {
        val resultado = useCase(
            versaoValida().copy(
                bancoHorasHabilitado = false,
                periodoBancoSemanas = 0
            )
        )
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Valido)
    }

    @Test
    fun `deve retornar Invalido quando carga horaria diaria e invalida`() {
        val resultado = useCase(versaoValida().copy(cargaHorariaDiariaMinutos = 0))
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.CargaHorariaInvalida })
    }

    @Test
    fun `deve retornar Invalido quando turno maximo e invalido`() {
        val resultado = useCase(versaoValida().copy(turnoMaximoMinutos = 721))
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.TurnoMaximoInvalido })
    }

    @Test
    fun `deve retornar Invalido quando dataFim e anterior a dataInicio`() {
        val resultado = useCase(
            versaoValida().copy(
                dataInicio = LocalDate.of(2026, 5, 1),
                dataFim = LocalDate.of(2026, 4, 1)
            )
        )
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.any { it is ValidarVersaoJornadaUseCase.ErroValidacao.DataFimAnteriorInicio })
    }

    @Test
    fun `deve acumular multiplos erros`() {
        val resultado = useCase(
            versaoValida().copy(
                jornadaMaximaDiariaMinutos = 0,
                diaInicioFechamentoRH = 30,
                turnoMaximoMinutos = 0
            )
        )
        assertTrue(resultado is ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido)
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertTrue(invalido.erros.size >= 3)
    }

    @Test
    fun `textos devem trazer um texto por erro, na ordem em que foram achados`() {
        val resultado = useCase(
            versaoValida().copy(
                jornadaMaximaDiariaMinutos = 0,
                diaInicioFechamentoRH = 30
            )
        )
        val invalido = resultado as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        // A junção por "\n" em português é conferida em TextosJornadaFidelidadeTest.
        assertEquals(
            listOf(TextoJornada.JORNADA_INVALIDA.texto(), TextoJornada.DIA_INICIO_INVALIDO.texto()),
            invalido.textos
        )
    }

    @Test
    fun `codigo de cada erro continua com o valor de antes`() {
        // O código passou a ser o nome da chave (C-88): os valores são os literais de antes da migração.
        assertEquals(
            listOf(
                "JORNADA_INVALIDA", "INTERVALO_INVALIDO", "DIA_INICIO_INVALIDO", "PERIODO_BANCO_INVALIDO",
                "CARGA_HORARIA_INVALIDA", "TURNO_MAXIMO_INVALIDO", "DATA_FIM_ANTERIOR_INICIO"
            ),
            listOf(
                ValidarVersaoJornadaUseCase.ErroValidacao.JornadaInvalida,
                ValidarVersaoJornadaUseCase.ErroValidacao.IntervaloInvalido,
                ValidarVersaoJornadaUseCase.ErroValidacao.DiaInicioFechamentoInvalido,
                ValidarVersaoJornadaUseCase.ErroValidacao.PeriodoBancoInvalido,
                ValidarVersaoJornadaUseCase.ErroValidacao.CargaHorariaInvalida,
                ValidarVersaoJornadaUseCase.ErroValidacao.TurnoMaximoInvalido,
                ValidarVersaoJornadaUseCase.ErroValidacao.DataFimAnteriorInicio
            ).map { it.codigo }
        )
    }

    @Test
    fun `a ordem das validacoes nao muda`() {
        val resultado = useCase(
            versaoValida().copy(
                jornadaMaximaDiariaMinutos = 0,
                intervaloMinimoInterjornadaMinutos = -1,
                diaInicioFechamentoRH = 30,
                bancoHorasHabilitado = true,
                cargaHorariaDiariaMinutos = 0,
                turnoMaximoMinutos = 0,
                dataFim = LocalDate.of(2025, 12, 31)
            )
        ) as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido
        assertEquals(
            listOf(
                "JORNADA_INVALIDA", "INTERVALO_INVALIDO", "DIA_INICIO_INVALIDO", "PERIODO_BANCO_INVALIDO",
                "CARGA_HORARIA_INVALIDA", "TURNO_MAXIMO_INVALIDO", "DATA_FIM_ANTERIOR_INICIO"
            ),
            resultado.erros.map { it.codigo }
        )
    }
}
