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

    @Test
    fun `pausa curta nao deve abater intervalo minimo da previsao final`() {
        // Cenário do chamado CHM-20260615-0B434720:
        //
        // 08:03 entrada
        // 12:01 saída para pausa curta
        // 12:18 retorno da pausa curta
        //
        // A pausa de 17 minutos não cumpre nem reduz o intervalo mínimo
        // indivisível de 60 minutos.
        every { contexto.jornadaDoDiaMinutos } returns 492
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val pontos = listOf(
            ponto(LocalTime.of(8, 3)),
            ponto(LocalTime.of(12, 1)),
            ponto(LocalTime.of(12, 18))
        )

        val resultado = useCase(pontos, contexto)

        // Trabalho concluído: 3h58min = 238 minutos.
        // Restante: 492 - 238 = 254 minutos.
        // Previsão: 12:18 + 254 minutos + 60 minutos = 17:32.
        assertEquals(
            LocalTime.of(17, 32),
            resultado.saidaShiftAtual
        )
        assertTrue(resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `duas pausas curtas nao devem ser somadas para cumprir intervalo minimo`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns null
        every { contexto.saidaIntervaloIdeal } returns null
        every { contexto.voltaIntervaloIdeal } returns null

        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(10, 0)),
            ponto(LocalTime.of(10, 30)),
            ponto(LocalTime.of(12, 30)),
            ponto(LocalTime.of(13, 0))
        )

        val resultado = useCase(pontos, contexto)

        assertEquals(
            LocalTime.of(18, 0),
            resultado.saidaShiftAtual
        )
        assertTrue(resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `intervalo continuo igual ao minimo deve liberar previsao sem novo almoco`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60

        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(12, 0)),
            ponto(LocalTime.of(13, 0))
        )

        val resultado = useCase(pontos, contexto)

        assertEquals(
            LocalTime.of(17, 0),
            resultado.saidaShiftAtual
        )
        assertTrue(resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `apos almoco previsao deve usar hora considerada do retorno`() {
        every { contexto.jornadaDoDiaMinutos } returns 492
        every { contexto.intervaloMinimoMinutos } returns 60

        val pontos = listOf(
            ponto(LocalTime.of(8, 32)),
            ponto(LocalTime.of(12, 28)),
            pontoComTolerancia(
                horaReal = LocalTime.of(13, 42),
                horaConsiderada = LocalTime.of(13, 28)
            )
        )

        val resultado = useCase(pontos, contexto)

        assertEquals(
            LocalTime.of(17, 44),
            resultado.saidaShiftAtual
        )
    }

    @Test
    fun `com cinco registros e almoco valido deve usar ultimo retorno considerado`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60

        val pontos = listOf(
            ponto(LocalTime.of(8, 0)),
            ponto(LocalTime.of(10, 0)),
            ponto(LocalTime.of(10, 15)),
            ponto(LocalTime.of(12, 0)),
            pontoComTolerancia(
                horaReal = LocalTime.of(13, 12),
                horaConsiderada = LocalTime.of(13, 0)
            )
        )

        val resultado = useCase(pontos, contexto)

        assertEquals(
            LocalTime.of(17, 15),
            resultado.saidaShiftAtual
        )
    }

    @Test
    fun `antes do almoco deve informar saida para intervalo e turno posterior`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 5))
            ),
            contextoJornadaDia = contexto
        )

        assertEquals(
            LocalTime.of(12, 5),
            resultado.saidaShiftAtual
        )

        assertEquals(
            1,
            resultado.proximosShifts.size
        )

        assertEquals(
            LocalTime.of(13, 5),
            resultado.proximosShifts.single().horaEntrada
        )

        assertEquals(
            LocalTime.of(17, 5),
            resultado.proximosShifts.single().horaSaida
        )
    }

    @Test
    fun `quinze registros devem permitir oitavo turno em andamento`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60

        val pontos = listOf(
            ponto(LocalTime.of(6, 0)),
            ponto(LocalTime.of(7, 0)),
            ponto(LocalTime.of(7, 10)),
            ponto(LocalTime.of(8, 10)),
            ponto(LocalTime.of(8, 20)),
            ponto(LocalTime.of(9, 20)),
            ponto(LocalTime.of(9, 30)),
            ponto(LocalTime.of(10, 30)),
            ponto(LocalTime.of(11, 30)),
            ponto(LocalTime.of(12, 30)),
            ponto(LocalTime.of(12, 40)),
            ponto(LocalTime.of(13, 40)),
            ponto(LocalTime.of(13, 50)),
            ponto(LocalTime.of(14, 50)),
            ponto(LocalTime.of(15, 0))
        )

        val resultado = useCase(pontos, contexto)

        /*
         * Sete turnos completos de uma hora totalizam 420 minutos.
         * Restam 60 minutos. Existe intervalo contínuo de uma hora entre
         * 10:30 e 11:30. O oitavo turno começa às 15:00.
         */
        assertEquals(
            LocalTime.of(16, 0),
            resultado.saidaShiftAtual
        )
    }

    @Test
    fun `dezesseis registros devem ser aceitos como oito turnos completos`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60

        val pontos = listOf(
            ponto(LocalTime.of(6, 0)),
            ponto(LocalTime.of(7, 0)),
            ponto(LocalTime.of(7, 10)),
            ponto(LocalTime.of(8, 10)),
            ponto(LocalTime.of(8, 20)),
            ponto(LocalTime.of(9, 20)),
            ponto(LocalTime.of(9, 30)),
            ponto(LocalTime.of(10, 30)),
            ponto(LocalTime.of(11, 30)),
            ponto(LocalTime.of(12, 30)),
            ponto(LocalTime.of(12, 40)),
            ponto(LocalTime.of(13, 40)),
            ponto(LocalTime.of(13, 50)),
            ponto(LocalTime.of(14, 50)),
            ponto(LocalTime.of(15, 0)),
            ponto(LocalTime.of(16, 0))
        )

        val resultado = useCase(pontos, contexto)

        /*
         * Oito turnos completos de uma hora totalizam a jornada de 480
         * minutos. Não existe outro horário de saída a prever.
         */
        assertNull(resultado.saidaShiftAtual)
        assertTrue(resultado.proximosShifts.isEmpty())
    }

    @Test
    fun `dezessete registros devem impedir previsao parcial`() {
        every { contexto.jornadaDoDiaMinutos } returns 540
        every { contexto.intervaloMinimoMinutos } returns 60

        val pontos = listOf(
            ponto(LocalTime.of(5, 0)),
            ponto(LocalTime.of(5, 30)),
            ponto(LocalTime.of(5, 40)),
            ponto(LocalTime.of(6, 10)),
            ponto(LocalTime.of(6, 20)),
            ponto(LocalTime.of(6, 50)),
            ponto(LocalTime.of(7, 0)),
            ponto(LocalTime.of(7, 30)),
            ponto(LocalTime.of(8, 30)),
            ponto(LocalTime.of(9, 0)),
            ponto(LocalTime.of(9, 10)),
            ponto(LocalTime.of(9, 40)),
            ponto(LocalTime.of(9, 50)),
            ponto(LocalTime.of(10, 20)),
            ponto(LocalTime.of(10, 30)),
            ponto(LocalTime.of(11, 0)),
            ponto(LocalTime.of(11, 10))
        )

        val resultado = useCase(pontos, contexto)

        assertNull(resultado.saidaShiftAtual)
        assertTrue(resultado.proximosShifts.isEmpty())
    }

    // ================================================================
    // PREVISÕES APÓS REGISTROS FUTUROS
    // ================================================================

    @Test
    fun `registro futuro 1 deve prever saida para almoco e turno posterior`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 0))
            ),
            contextoJornadaDia = contexto
        )

        assertEquals(
            "Com apenas a entrada, o próximo registro previsto é a saída para o almoço.",
            LocalTime.of(12, 0),
            resultado.saidaShiftAtual
        )

        assertEquals(
            1,
            resultado.proximosShifts.size
        )

        val turnoFuturo = resultado.proximosShifts.single()

        assertEquals(
            LocalTime.of(13, 0),
            turnoFuturo.horaEntrada
        )

        assertEquals(
            LocalTime.of(17, 0),
            turnoFuturo.horaSaida
        )
    }

    @Test
    fun `registro futuro 2 deve prever retorno do almoco e saida final`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 0)),
                ponto(LocalTime.of(12, 0))
            ),
            contextoJornadaDia = contexto
        )

        assertNull(
            "Durante o intervalo não existe saída do turno atual a prever.",
            resultado.saidaShiftAtual
        )

        assertEquals(
            1,
            resultado.proximosShifts.size
        )

        val turnoFuturo = resultado.proximosShifts.single()

        assertEquals(
            "O retorno previsto deve respeitar o intervalo mínimo completo.",
            LocalTime.of(13, 0),
            turnoFuturo.horaEntrada
        )

        assertEquals(
            LocalTime.of(17, 0),
            turnoFuturo.horaSaida
        )
    }

    @Test
    fun `registro futuro 3 deve prever somente saida final apos almoco`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 0)),
                ponto(LocalTime.of(12, 0)),
                ponto(LocalTime.of(13, 0))
            ),
            contextoJornadaDia = contexto
        )

        assertEquals(
            LocalTime.of(17, 0),
            resultado.saidaShiftAtual
        )

        assertTrue(
            resultado.proximosShifts.isEmpty()
        )
    }

    @Test
    fun `inicio atrasado deve deslocar todas as previsoes futuras`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 20))
            ),
            contextoJornadaDia = contexto
        )

        assertEquals(
            "Uma entrada vinte minutos atrasada desloca a saída prevista para almoço.",
            LocalTime.of(12, 20),
            resultado.saidaShiftAtual
        )

        val turnoFuturo = resultado.proximosShifts.single()

        assertEquals(
            LocalTime.of(13, 20),
            turnoFuturo.horaEntrada
        )

        assertEquals(
            LocalTime.of(17, 20),
            turnoFuturo.horaSaida
        )
    }

    @Test
    fun `saida antecipada para almoco deve recalcular retorno e saida futura`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 0)),
                ponto(LocalTime.of(11, 30))
            ),
            contextoJornadaDia = contexto
        )

        val turnoFuturo = resultado.proximosShifts.single()

        assertEquals(
            LocalTime.of(12, 30),
            turnoFuturo.horaEntrada
        )

        /*
         * Foram trabalhadas 3h30 antes do almoço.
         * Restam 4h30, então a saída prevista fica em 17:00.
         */
        assertEquals(
            LocalTime.of(17, 0),
            turnoFuturo.horaSaida
        )
    }

    @Test
    fun `retorno futuro com tolerancia deve usar hora considerada na previsao`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 0)),
                ponto(LocalTime.of(12, 0)),
                pontoComTolerancia(
                    horaReal = LocalTime.of(13, 15),
                    horaConsiderada = LocalTime.of(13, 0)
                )
            ),
            contextoJornadaDia = contexto
        )

        assertEquals(
            "A previsão deve partir da hora considerada já registrada.",
            LocalTime.of(17, 0),
            resultado.saidaShiftAtual
        )
    }

    @Test
    fun `pausa futura curta apos almoco nao deve criar novo almoco`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 0)),
                ponto(LocalTime.of(12, 0)),
                ponto(LocalTime.of(13, 0)),
                ponto(LocalTime.of(15, 0)),
                ponto(LocalTime.of(15, 10))
            ),
            contextoJornadaDia = contexto
        )

        /*
         * Trabalho concluído:
         * 08:00 até 12:00 = 240 minutos
         * 13:00 até 15:00 = 120 minutos
         *
         * Total = 360 minutos
         * Restante = 120 minutos
         *
         * A nova entrada é 15:10, então a saída prevista é 17:10.
         */
        assertEquals(
            LocalTime.of(17, 10),
            resultado.saidaShiftAtual
        )

        assertTrue(
            resultado.proximosShifts.isEmpty()
        )
    }

    @Test
    fun `registros futuros fora de ordem devem ser ordenados antes da previsao`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns LocalTime.of(8, 0)
        every { contexto.saidaIntervaloIdeal } returns LocalTime.of(12, 0)
        every { contexto.voltaIntervaloIdeal } returns LocalTime.of(13, 0)

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(13, 0)),
                ponto(LocalTime.of(8, 0)),
                ponto(LocalTime.of(12, 0))
            ),
            contextoJornadaDia = contexto
        )

        assertEquals(
            "A ordem de entrada da lista não pode alterar a previsão.",
            LocalTime.of(17, 0),
            resultado.saidaShiftAtual
        )
    }

    @Test
    fun `sem horarios ideais deve prever saida final reservando intervalo minimo`() {
        every { contexto.jornadaDoDiaMinutos } returns 480
        every { contexto.intervaloMinimoMinutos } returns 60
        every { contexto.entradaIdeal } returns null
        every { contexto.saidaIntervaloIdeal } returns null
        every { contexto.voltaIntervaloIdeal } returns null

        val resultado = useCase(
            pontosRegistrados = listOf(
                ponto(LocalTime.of(8, 0))
            ),
            contextoJornadaDia = contexto
        )

        /*
         * Sem horários ideais não é possível prever a hora exata do almoço.
         * A saída final continua reservando jornada de 8h e intervalo de 1h.
         */
        assertEquals(
            LocalTime.of(17, 0),
            resultado.saidaShiftAtual
        )

        assertTrue(
            resultado.proximosShifts.isEmpty()
        )
    }

}
