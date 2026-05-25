package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes para CalcularPrevisaoPontosUseCase — cenários 0 a 4 pontos (roadmap 4.1.8).
 */
class CalcularPrevisaoPontosUseCaseTest {

    private lateinit var useCase: CalcularPrevisaoPontosUseCase

    // Jornada padrão: 8h trabalho, 1h intervalo (12h–13h), entrada ideal 08h → saída final 17h
    private lateinit var contexto: ContextoJornadaDia

    private fun ponto(hora: LocalTime, empregoId: Long = 1L): Ponto = Ponto(
        empregoId = empregoId,
        dataHora = LocalDateTime.of(LocalDate.of(2026, 5, 5), hora),
        horaConsiderada = hora
    )

    private fun pontoComTolerancia(
        horaReal: LocalTime,
        horaConsiderada: LocalTime,
        empregoId: Long = 1L
    ): Ponto = Ponto(
        empregoId = empregoId,
        dataHora = LocalDateTime.of(LocalDate.of(2026, 5, 5), horaReal),
        horaConsiderada = horaConsiderada
    )

    @Before
    fun setup() {
        useCase = CalcularPrevisaoPontosUseCase()

        contexto = mockk(relaxed = true)
        every { contexto.jornadaDoDiaMinutos } returns 480        // 8 horas
        every { contexto.intervaloMinimoMinutos } returns 60       // 1 hora
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)
    }

    @Test
    fun `com 0 pontos registrados deve retornar previsao vazia`() {
        val resultado = useCase(emptyList(), contexto)

        assertNull("Sem pontos, não há saída prevista do turno.", resultado.saidaShiftAtual)
        assertTrue("Sem pontos, não há próximos shifts.", resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `com 1 ponto (entrada) deve calcular saida para intervalo`() {
        val pontos = listOf(ponto(LocalTime.of(8, 0)))

        val resultado = useCase(pontos, contexto)

        // Offset = entradaReal(08:00) − entradaIdeal(08:00) = 0 min
        // saidaShiftAtual = saidaIntervaloIdeal + offset = 12:00
        // proximoShift: entrada=13:00, saída=08:00+8h+1h=17:00
        assertNotNull(
            "Com 1 ponto, deve haver saída prevista para o intervalo.",
            resultado.saidaShiftAtual
        )
        assertEquals(LocalTime.of(12, 0), resultado.saidaShiftAtual)
        assertEquals(1, resultado.proximosShifts.size)
        assertEquals(LocalTime.of(13, 0), resultado.proximosShifts[0].horaEntrada)
        assertEquals(LocalTime.of(17, 0), resultado.proximosShifts[0].horaSaida)
    }

    @Test
    fun `com 2 pontos (entrada + saida almoco) deve calcular volta e saida final`() {
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(12, 0))
        )

        val resultado = useCase(pontos, contexto)

        // n=2: usuário está no intervalo → saidaShiftAtual = null
        // voltaIntervaloReal = saidaReal(12:00) + intervaloMinimo(60min) = 13:00
        // saidaFinal = 08:00 + 480min + 60min = 17:00
        assertNull(
            "Com 2 pontos, usuário no intervalo — sem turno aberto.",
            resultado.saidaShiftAtual
        )
        assertEquals(1, resultado.proximosShifts.size)
        assertEquals(LocalTime.of(13, 0), resultado.proximosShifts[0].horaEntrada)
        assertEquals(LocalTime.of(17, 0), resultado.proximosShifts[0].horaSaida)
    }

    @Test
    fun `com 3 pontos (entrada + almoco completo) deve calcular saida final`() {
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(12, 0)),
            ponto(LocalTime.of(13, 0))
        )

        val resultado = useCase(pontos, contexto)

        // n=3: saidaShiftAtual = saidaFinal = 17:00; nenhum próximo shift
        assertNotNull("Com 3 pontos, deve haver saída final prevista.", resultado.saidaShiftAtual)
        assertEquals(LocalTime.of(17, 0), resultado.saidaShiftAtual)
        assertTrue("Com 3 pontos, nenhum próximo shift.", resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `com 3 pontos e almoco estendido deve calcular saida baseada no retorno real`() {
        // Cenário do bug CHM-20260522-4295E4C8:
        // entrada 06:20, saída almoço 11:45, retorno 13:57 (2h12 de almoço real vs 1h ideal)
        // A previsão anterior retornava 15:32 (já no passado às 15:54).
        // O correto é: 13:57 + (492 − 325) = 13:57 + 167min = 16:44
        every { contexto.jornadaDoDiaMinutos } returns 492   // 8h 12min
        every { contexto.entradaIdeal } returns LocalTime.of(6, 20)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(11, 45)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(12, 45) // ideal 1h

        val pontos = listOf(
            ponto(LocalTime.of(6, 20)),
            ponto(LocalTime.of(11, 45)),
            ponto(LocalTime.of(13, 57))  // retornou 1h12 além do intervalo mínimo
        )

        val resultado = useCase(pontos, contexto)

        assertNotNull("Com 3 pontos, deve haver saída final prevista.", resultado.saidaShiftAtual)
        assertEquals(
            "Saída deve ser baseada no retorno real do almoço, não no intervalo ideal configurado",
            LocalTime.of(16, 44),
            resultado.saidaShiftAtual
        )
        assertTrue("Com 3 pontos, nenhum próximo shift.", resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `com 3 pontos e tolerancia no retorno do almoco deve usar hora considerada para saida prevista`() {
        // Cenário exato do chamado CHM-20260525-24E03719:
        // Entrada 08:32, saída almoço 12:28, retorno real 13:42 → considerado 13:28 (14min tolerância)
        // Jornada: 8h12 = 492min
        // Minutos trabalhados 1º turno: 08:32→12:28 = 236min
        // Minutos restantes: 492 − 236 = 256min
        // Saída CORRETA: 13:28 + 256min = 17:44 (usa hora considerada)
        // Saída ERRADA (bug): 13:42 + 256min = 17:58 (usava hora real)
        every { contexto.jornadaDoDiaMinutos } returns 492  // 8h12min
        every { contexto.entradaIdeal } returns LocalTime.of(8, 32)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 28)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 28)

        val pontos = listOf(
            ponto(LocalTime.of(8, 32)),
            ponto(LocalTime.of(12, 28)),
            pontoComTolerancia(
                horaReal = LocalTime.of(13, 42),
                horaConsiderada = LocalTime.of(13, 28)
            )
        )

        val resultado = useCase(pontos, contexto)

        assertNotNull("Com 3 pontos, deve haver saída final prevista.", resultado.saidaShiftAtual)
        assertEquals(
            "Saída deve usar hora CONSIDERADA do retorno (13:28), não a hora REAL (13:42)",
            LocalTime.of(17, 44),
            resultado.saidaShiftAtual
        )
        assertTrue("Com 3 pontos, nenhum próximo shift.", resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `com 3 pontos e tolerancia na entrada deve usar hora considerada no calculo da jornada`() {
        // Entrada real 08:05 → considerada 08:00 (5min de tolerância na entrada)
        // Saída almoço: 12:00, Retorno: 13:00
        // Minutos trabalhados com hora considerada (08:00): 08:00→12:00 = 240min
        // Minutos restantes: 480 − 240 = 240min
        // Saída CORRETA: 13:00 + 240min = 17:00 (usa hora considerada)
        // Saída ERRADA (bug): 13:00 + (480 − 235) = 13:00 + 245min = 17:05 (usava hora real 08:05)
        val pontos = listOf(
            pontoComTolerancia(
                horaReal = LocalTime.of(8, 5),
                horaConsiderada = LocalTime.of(8, 0)
            ),
            ponto(LocalTime.of(12, 0)),
            ponto(LocalTime.of(13, 0))
        )

        val resultado = useCase(pontos, contexto)

        assertNotNull("Com 3 pontos, deve haver saída final prevista.", resultado.saidaShiftAtual)
        assertEquals(
            "Saída deve usar hora CONSIDERADA da entrada (08:00), não a hora REAL (08:05)",
            LocalTime.of(17, 0),
            resultado.saidaShiftAtual
        )
        assertTrue("Com 3 pontos, nenhum próximo shift.", resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `com 2 pontos e tolerancia na saida para almoco deve usar hora considerada para calcular volta`() {
        // Saída para almoço: real 12:14 → considerada 12:00 (14min tolerância)
        // voltaIntervaloEfetiva = horaConsiderada(12:00) + intervaloMinimo(60min) = 13:00
        // saidaFinal = horaEntrada(08:00) + jornada(480) + intervalo(60) = 17:00
        // COM BUG: voltaIntervalo = 12:14 + 60min = 13:14 (errado)
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            pontoComTolerancia(
                horaReal = LocalTime.of(12, 14),
                horaConsiderada = LocalTime.of(12, 0)
            )
        )

        val resultado = useCase(pontos, contexto)

        assertNull("Com 2 pontos, usuário no intervalo — sem turno aberto.", resultado.saidaShiftAtual)
        assertEquals(1, resultado.proximosShifts.size)
        assertEquals(
            "Volta prevista deve usar hora CONSIDERADA da saída almoço (12:00), não real (12:14)",
            LocalTime.of(13, 0),
            resultado.proximosShifts[0].horaEntrada
        )
        assertEquals(LocalTime.of(17, 0), resultado.proximosShifts[0].horaSaida)
    }

    @Test
    fun `com 4 pontos (jornada completa) deve retornar previsao vazia`() {
        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(12, 0)),
            ponto(LocalTime.of(13, 0)),
            ponto(LocalTime.of(17, 0))
        )

        val resultado = useCase(pontos, contexto)

        // n=4 (else): PrevisaoPontos vazio
        assertNull("Jornada completa — sem saída prevista.", resultado.saidaShiftAtual)
        assertTrue("Jornada completa — nenhum próximo shift.", resultado.proximosShifts.isEmpty())
    }
}
