package br.com.tlmacedo.meuponto.domain.mapper

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes unitários de PontoIntervaloMapper.toIntervalosPonto().
 *
 * Cobre: pareamento de turnos, cálculo de pausas, aplicação de tolerância
 * (incluindo regressão do bug de mascaramento de tolerância por default=0
 * em HorarioDiaSemana — corrigido em 1.1).
 */
class PontoIntervaloMapperTest {

    private val DATA = LocalDate.of(2026, 5, 5)

    private fun ponto(
        hora: String,
        horaConsiderada: String? = null
    ): Ponto {
        val horaParsed = LocalTime.parse(hora)
        val horaConsideradaParsed = horaConsiderada?.let { LocalTime.parse(it) } ?: horaParsed
        return Ponto(
            empregoId = 1L,
            dataHora = LocalDateTime.of(DATA, horaParsed),
            horaConsiderada = horaConsideradaParsed
        )
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 1. Pareamento básico de turnos
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `lista vazia retorna lista vazia`() {
        val resultado = emptyList<Ponto>().toIntervalosPonto()
        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `um ponto gera turno aberto`() {
        val resultado = listOf(ponto("08:00")).toIntervalosPonto()

        assertEquals(1, resultado.size)
        assertTrue(resultado[0].aberto)
        assertNull(resultado[0].saida)
    }

    @Test
    fun `dois pontos geram um turno fechado`() {
        val resultado = listOf(ponto("08:00"), ponto("17:00")).toIntervalosPonto()

        assertEquals(1, resultado.size)
        assertFalse(resultado[0].aberto)
        assertEquals(540, resultado[0].duracaoTurnoMinutos)
    }

    @Test
    fun `quatro pontos geram dois turnos sem pausa de almoco classificada`() {
        val resultado = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(2, resultado.size)
        // Turno 1: 08:00–12:00 = 240 min
        assertEquals(240, resultado[0].duracaoTurnoMinutos)
        // Turno 2: 13:00–17:00 = 240 min
        assertEquals(240, resultado[1].duracaoTurnoMinutos)
        // Pausa entre turnos: 60 min (exatamente o mínimo)
        assertEquals(60, resultado[1].pausaAntesMinutosReal)
        assertEquals(TipoPausa.ALMOCO, resultado[1].tipoPausa)
    }

    @Test
    fun `seis pontos geram tres turnos independentes`() {
        val resultado = listOf(
            ponto("08:00"), ponto("10:00"),
            ponto("10:30"), ponto("12:00"),
            ponto("13:00"), ponto("18:00")
        ).toIntervalosPonto(intervaloMinimoMinutos = 60)

        assertEquals(3, resultado.size)
        assertEquals(120, resultado[0].duracaoTurnoMinutos) // 08:00–10:00
        assertEquals(90, resultado[1].duracaoTurnoMinutos)  // 10:30–12:00
        assertEquals(300, resultado[2].duracaoTurnoMinutos) // 13:00–18:00
        assertEquals(510, resultado.sumOf { it.duracaoTurnoMinutos })
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. Tolerância de retorno de intervalo
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `intervalo exatamente no minimo nao recebe tolerancia`() {
        // Intervalo = 60 min (= mínimo). Elegibilidade requer > mínimo.
        val resultado = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertFalse(resultado[1].toleranciaAplicada)
        assertEquals(60, resultado[1].pausaAntesMinutosReal)
        assertEquals(60, resultado[1].pausaAntesMinutosConsiderada)
    }

    @Test
    fun `intervalo dentro da janela de tolerancia deve ser corrigido para minimo`() {
        // Intervalo real = 65 min (mínimo=60, tolerância=10). Deve ser considerado como 60.
        val resultado = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:05"), ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertTrue(
            "Tolerância deve ser aplicada para retorno 5 min acima do mínimo",
            resultado[1].toleranciaAplicada
        )
        assertEquals(65, resultado[1].pausaAntesMinutosReal)
        assertEquals(60, resultado[1].pausaAntesMinutosConsiderada)
    }

    @Test
    fun `intervalo acima da janela de tolerancia nao deve ser corrigido`() {
        // Intervalo real = 75 min (mínimo=60, tolerância=10). Fora da janela.
        val resultado = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:15"), ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertFalse(resultado[1].toleranciaAplicada)
        assertEquals(75, resultado[1].pausaAntesMinutosReal)
        assertEquals(75, resultado[1].pausaAntesMinutosConsiderada)
    }

    @Test
    fun `sem tolerancia configurada nenhum intervalo deve ser corrigido`() {
        // Tolerância = 0 → nenhum intervalo é elegível
        val resultado = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:05"), ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 0
        )

        assertFalse(resultado[1].toleranciaAplicada)
    }

    @Test
    fun `tolerancia aplicada impacta duracaoTurnoMinutos do turno seguinte`() {
        // Sem tolerância: turno 2 = 13:05–17:00 = 235 min
        // Com tolerância: entrada considerada = 12:00 + 60min = 13:00 → turno 2 = 240 min
        val semTolerancia = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:05"), ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 0,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        val comTolerancia = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:05"), ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(235, semTolerancia[1].duracaoTurnoMinutos)
        assertEquals(240, comTolerancia[1].duracaoTurnoMinutos)
    }

    @Test
    fun `apenas um intervalo recebe tolerancia por dia mesmo com dois elegiveis`() {
        // Dois intervalos elegíveis: 62 min e 63 min. Apenas um deve receber.
        val resultado = listOf(
            ponto("07:00"), ponto("10:00"),
            ponto("11:02"), ponto("13:00"),
            ponto("14:03"), ponto("18:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        val comTolerancia = resultado.count { it.toleranciaAplicada }
        assertEquals("Apenas um turno pode receber tolerância por dia", 1, comTolerancia)
    }

    @Test
    fun `tolerancia seleciona intervalo cuja saida esta mais proxima do horario de almoco`() {
        // saidaIntervaloIdeal = 12:00 (horário de saída para o almoço configurado na jornada)
        // Pausa 1: saída anterior = 10:00 → distância = 120 min da ideal
        // Pausa 2: saída anterior = 12:00 → distância = 0 min da ideal (ganha)
        val resultado = listOf(
            ponto("07:00"), ponto("10:00"),
            ponto("11:02"), ponto("12:00"), // saída do turno 2 = 12:00 (ideal)
            ponto("13:03"), ponto("18:00")  // pausa 63 min — elegível
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        // Turno 2 (índice 1): saída=10:00, distância=120 min de 12:00 — perde
        // Turno 3 (índice 2): saída=12:00, distância=0 min de 12:00 — ganha
        assertFalse("Turno 2 não deve receber tolerância", resultado[1].toleranciaAplicada)
        assertTrue("Turno 3 deve receber tolerância", resultado[2].toleranciaAplicada)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. Tipos de pausa
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `pausa de ate 30 min classificada como CAFE`() {
        val resultado = listOf(
            ponto("08:00"), ponto("10:00"),
            ponto("10:20"), ponto("17:00")
        ).toIntervalosPonto(intervaloMinimoMinutos = 60)

        assertEquals(TipoPausa.CAFE, resultado[1].tipoPausa)
    }

    @Test
    fun `pausa maior que minimo classificada como ALMOCO`() {
        val resultado = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:10"), ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(TipoPausa.ALMOCO, resultado[1].tipoPausa)
    }

    @Test
    fun `pausa entre 31 e 59 min classificada como SAIDA_RAPIDA`() {
        val resultado = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("12:45"), ponto("17:00")
        ).toIntervalosPonto(intervaloMinimoMinutos = 60)

        assertEquals(TipoPausa.SAIDA_RAPIDA, resultado[1].tipoPausa)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. Hora considerada como fonte de cálculo
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `duracao do turno deve usar hora considerada e nao hora real`() {
        // Entrada real 08:05, mas tolerância considerou 08:00.
        // Saída real/considerada 12:00.
        //
        // Correto: 240min.
        // Errado se usar hora real: 235min.
        val resultado = listOf(
            ponto("08:05", horaConsiderada = "08:00"),
            ponto("12:00")
        ).toIntervalosPonto()

        assertEquals(1, resultado.size)
        assertEquals(240, resultado[0].duracaoTurnoMinutos)
    }

    @Test
    fun `pausa exibe real bruto e considerado quando horaConsiderada ja armazenada`() {
        // Retorno real 13:05, horaConsiderada=13:00 já salvo no banco.
        // Real bruto = 65 min (12:00→13:05). Considerado = 60 min (12:00→13:00).
        // Duração do turno usa horaConsiderada: 13:00→17:00 = 240 min.
        val resultado = listOf(
            ponto("08:00"),
            ponto("12:00"),
            ponto("13:05", horaConsiderada = "13:00"),
            ponto("17:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(2, resultado.size)
        assertEquals(65, resultado[1].pausaAntesMinutosReal)
        assertEquals(60, resultado[1].pausaAntesMinutosConsiderada)
        assertTrue(resultado[1].toleranciaAplicada)
        assertEquals(240, resultado[1].duracaoTurnoMinutos)
        assertEquals(480, resultado.sumOf { it.duracaoTurnoMinutos })
    }

    @Test
    fun `turno aberto de dia passado nao deve projetar ate agora`() {
        // Dia passado com ponto ímpar é inconsistência, não turno em andamento.
        // Portanto, o turno aberto deve contribuir 0min no mapper.
        val ontem = LocalDate.now().minusDays(1)
        val pontoOntem = Ponto(
            empregoId = 1L,
            dataHora = ontem.atTime(8, 0),
            horaConsiderada = LocalTime.of(8, 0)
        )

        val resultado = listOf(pontoOntem).toIntervalosPonto()

        assertEquals(1, resultado.size)
        assertTrue(resultado[0].aberto)
        assertEquals(0, resultado[0].duracaoTurnoMinutos)
    }

    @Test
    fun `primeiro intervalo minimo consome almoco e bloqueia tolerancia posterior quando desativado`() {
        val data = LocalDate.of(2026, 6, 17)

        fun pontoDoDia(
            hora: String,
            horaConsiderada: String? = null
        ): Ponto {
            val horaReal = LocalTime.parse(hora)
            return Ponto(
                empregoId = 1L,
                dataHora = LocalDateTime.of(data, horaReal),
                horaConsiderada = horaConsiderada
                    ?.let(LocalTime::parse)
                    ?: horaReal
            )
        }

        val resultado = listOf(
            pontoDoDia("08:20"),
            pontoDoDia("12:50"),
            pontoDoDia("13:50"),
            pontoDoDia("18:29"),
            /*
             * Simula também uma hora considerada antiga indevida.
             * Com o modo desativado, só o almoço principal (12:50–13:50)
             * pode receber tolerância; este segundo intervalo não pode
             * exibir tolerância aplicada.
             */
            pontoDoDia("19:39", horaConsiderada = "19:29"),
            pontoDoDia("20:43")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            toleranciaAplicadaPrimeiroIntervalo = false
        )

        assertEquals(3, resultado.size)

        assertEquals(TipoPausa.ALMOCO, resultado[1].tipoPausa)
        assertEquals(60, resultado[1].pausaAntesMinutosReal)
        assertEquals(60, resultado[1].pausaAntesMinutosConsiderada)
        assertFalse(resultado[1].toleranciaAplicada)

        assertEquals(TipoPausa.SAIDA_RAPIDA, resultado[2].tipoPausa)
        assertEquals(70, resultado[2].pausaAntesMinutosReal)
        assertEquals(70, resultado[2].pausaAntesMinutosConsiderada)
        assertFalse(resultado[2].toleranciaAplicada)
    }

    @Test
    fun `dia 17 de junho de 2026 ativado transfere tolerancia para pausa da noite rotulada como jantar`() {
        val data = LocalDate.of(2026, 6, 17)

        fun pontoDoDia(hora: String): Ponto {
            val horaReal = LocalTime.parse(hora)
            return Ponto(
                empregoId = 1L,
                dataHora = LocalDateTime.of(data, horaReal),
                horaConsiderada = horaReal
            )
        }

        val resultado = listOf(
            pontoDoDia("08:20"),
            pontoDoDia("12:50"),
            pontoDoDia("13:50"),
            pontoDoDia("18:29"),
            pontoDoDia("19:39"),
            pontoDoDia("20:43")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            toleranciaAplicadaPrimeiroIntervalo = true
        )

        assertEquals(3, resultado.size)

        assertEquals(TipoPausa.ALMOCO, resultado[1].tipoPausa)
        assertEquals(60, resultado[1].pausaAntesMinutosConsiderada)
        assertFalse(resultado[1].toleranciaAplicada)

        assertEquals(TipoPausa.JANTAR, resultado[2].tipoPausa)
        assertEquals(70, resultado[2].pausaAntesMinutosReal)
        assertEquals(60, resultado[2].pausaAntesMinutosConsiderada)
        assertTrue(resultado[2].toleranciaAplicada)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. Transferência de abono do almoço para pausa posterior
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `almoco principal acima da tolerancia transfere abono para pausa seguinte elegivel`() {
        // Almoço 11:55-13:20 (85min) excede a tolerância (limite 70min).
        // Pausa seguinte 13:30-14:35 (65min) é elegível e recebe o abono.
        val resultado = listOf(
            ponto("08:00"), ponto("11:55"),
            ponto("13:20"), ponto("13:30"),
            ponto("14:35"), ponto("18:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(TipoPausa.ALMOCO, resultado[1].tipoPausa)
        assertFalse(
            "Almoço principal excedeu a tolerância, não deve receber ajuste.",
            resultado[1].toleranciaAplicada
        )

        assertTrue(
            "Pausa seguinte elegível deve receber o ajuste transferido.",
            resultado[2].toleranciaAplicada
        )
        assertEquals(60, resultado[2].pausaAntesMinutosConsiderada)
    }

    @Test
    fun `pausa que recebe abono transferido antes das 16h e rotulada como saida com retorno`() {
        val resultado = listOf(
            ponto("08:00"), ponto("11:55"),
            ponto("13:20"), ponto("13:30"),
            ponto("14:35"), ponto("18:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(TipoPausa.SAIDA_COM_RETORNO, resultado[2].tipoPausa)
    }

    @Test
    fun `pausa que recebe abono transferido entre 16h e 18h e rotulada como lanche`() {
        val resultado = listOf(
            ponto("08:00"), ponto("11:55"),
            ponto("13:20"), ponto("16:00"),
            ponto("17:05"), ponto("20:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertTrue(resultado[2].toleranciaAplicada)
        assertEquals(TipoPausa.LANCHE, resultado[2].tipoPausa)
    }

    @Test
    fun `pausa que recebe abono transferido a partir das 18h e rotulada como jantar`() {
        val resultado = listOf(
            ponto("08:00"), ponto("11:55"),
            ponto("13:20"), ponto("19:00"),
            ponto("20:05"), ponto("22:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertTrue(resultado[2].toleranciaAplicada)
        assertEquals(TipoPausa.JANTAR, resultado[2].tipoPausa)
    }

    @Test
    fun `sem par seguinte elegivel nenhuma pausa recebe abono`() {
        // Almoço 11:55-13:20 (85min) excede. Pausa seguinte 13:30-16:00
        // (150min) também excede o limite — nenhuma pausa é elegível.
        val resultado = listOf(
            ponto("08:00"), ponto("11:55"),
            ponto("13:20"), ponto("13:30"),
            ponto("16:00"), ponto("18:00")
        ).toIntervalosPonto(
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(0, resultado.count { it.toleranciaAplicada })
    }

}
