package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes unitários da regra oficial de horaConsiderada.
 */
class RecalcularPontosDiaUseCaseTest {

    private val data = LocalDate.of(2026, 5, 5)

    private val useCase = RecalcularPontosDiaUseCase(
        pontoRepository = mockk<PontoRepository>(relaxed = true),
        obterContextoJornadaDiaUseCase = mockk<ObterContextoJornadaDiaUseCase>(relaxed = true)
    )

    private fun ponto(
        id: Long,
        hora: String,
        horaConsiderada: String? = null
    ): Ponto {
        val horaReal = LocalTime.parse(hora)
        val horaCalculo = horaConsiderada?.let(LocalTime::parse) ?: horaReal

        return Ponto(
            id = id,
            empregoId = 1L,
            dataHora = LocalDateTime.of(data, horaReal),
            horaConsiderada = horaCalculo
        )
    }

    private fun contexto(
        intervaloMinimoMinutos: Int = 60,
        toleranciaVoltaIntervaloMinutos: Int = 0,
        saidaIntervaloIdeal: LocalTime? = LocalTime.of(12, 0),
        toleranciaAplicadaPrimeiroIntervalo: Boolean = true
    ): ContextoJornadaDia {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = 1L,
            dataInicio = data.minusDays(30),
            intervaloMinimoAlmocoMinutos = intervaloMinimoMinutos,
            toleranciaRetornoIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            cargaHorariaDiariaMinutos = 480,
            toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo
        )

        val horario = HorarioDiaSemana(
            id = 1L,
            empregoId = 1L,
            versaoJornadaId = versao.id,
            diaSemana = DiaSemana.TERCA,
            ativo = true,
            cargaHorariaMinutos = 480,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = saidaIntervaloIdeal,
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0),
            intervaloMinimoMinutos = 15
        )

        return ContextoJornadaDia(
            empregoId = 1L,
            data = data,
            diaSemana = DiaSemana.TERCA,
            emprego = mockk<Emprego>(relaxed = true),
            configuracaoEmprego = mockk<ConfiguracaoEmprego>(relaxed = true),
            versaoJornada = versao,
            horarioDiaSemana = horario,
            jornadaDoDiaMinutos = 480,
            acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = intervaloMinimoMinutos,
            toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            turnoMaximoMinutos = 360,
            jornadaMaximaDiariaMinutos = 600,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = false,
            toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = saidaIntervaloIdeal,
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0)
        )
    }

    private fun calcular(
        pontos: List<Ponto>,
        intervaloMinimoMinutos: Int = 60,
        toleranciaVoltaIntervaloMinutos: Int = 0,
        saidaIntervaloIdeal: LocalTime? = LocalTime.of(12, 0),
        toleranciaAplicadaPrimeiroIntervalo: Boolean = true
    ): List<Ponto> {
        return useCase.calcularSemPersistir(
            pontos = pontos,
            contexto = contexto(
                intervaloMinimoMinutos = intervaloMinimoMinutos,
                toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
                saidaIntervaloIdeal = saidaIntervaloIdeal,
                toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo
            )
        )
    }

    @Test
    fun `primeira entrada deve manter hora real mesmo com tolerancia configurada`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:05"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "17:00")
            ),
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(8, 5), resultado.first { it.id == 1L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 1L }.temAjusteTolerancia)
    }

    @Test
    fun `saida de turno deve manter hora real mesmo com tolerancia configurada`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:05"),
                ponto(3, "13:00"),
                ponto(4, "17:00")
            ),
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(12, 5), resultado.first { it.id == 2L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 2L }.temAjusteTolerancia)
    }

    @Test
    fun `tolerancia zero deve manter retorno do intervalo com hora real`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:05"),
                ponto(4, "17:00")
            ),
            toleranciaVoltaIntervaloMinutos = 0
        )

        assertEquals(LocalTime.of(13, 5), resultado.first { it.id == 3L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 3L }.temAjusteTolerancia)
    }

    @Test
    fun `tolerancia cinco minutos dentro da janela deve considerar volta no minimo`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:05"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 5
        )

        assertEquals(LocalTime.of(13, 0), resultado.first { it.id == 3L }.horaConsiderada)
        assertEquals(5, resultado.first { it.id == 3L }.diferencaToleranciaMinutos)
    }

    @Test
    fun `tolerancia cinco minutos fora da janela deve manter hora real`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:06"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 5
        )

        assertEquals(LocalTime.of(13, 6), resultado.first { it.id == 3L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 3L }.temAjusteTolerancia)
    }

    @Test
    fun `tolerancia dez minutos no limite deve considerar volta no minimo`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:10"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(13, 0), resultado.first { it.id == 3L }.horaConsiderada)
        assertEquals(10, resultado.first { it.id == 3L }.diferencaToleranciaMinutos)
    }

    @Test
    fun `intervalo exatamente no minimo nao deve receber ajuste de tolerancia`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(13, 0), resultado.first { it.id == 3L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 3L }.temAjusteTolerancia)
    }

    @Test
    fun `apenas um retorno deve receber tolerancia escolhendo saida mais proxima do almoco ideal`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "07:00"),
                ponto(2, "10:00"),
                ponto(3, "11:05"),
                ponto(4, "12:00"),
                ponto(5, "13:04"),
                ponto(6, "18:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        val primeiroRetornoElegivel = resultado.first { it.id == 3L }
        val retornoAlmoco = resultado.first { it.id == 5L }

        assertEquals(LocalTime.of(11, 5), primeiroRetornoElegivel.horaConsiderada)
        assertFalse(primeiroRetornoElegivel.temAjusteTolerancia)

        assertEquals(LocalTime.of(13, 0), retornoAlmoco.horaConsiderada)
        assertEquals(4, retornoAlmoco.diferencaToleranciaMinutos)

        assertEquals(1, resultado.count { it.temAjusteTolerancia })
    }

    @Test
    fun `recalculo deve limpar hora considerada antiga quando ponto nao recebe tolerancia`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:05", horaConsiderada = "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10
        )

        val primeiraEntrada = resultado.first { it.id == 1L }

        assertEquals(LocalTime.of(8, 5), primeiraEntrada.horaConsiderada)
        assertFalse(primeiraEntrada.temAjusteTolerancia)
    }

    @Test
    fun `recalculo deve ordenar pelo horario real ao corrigir ponto fora de ordem cronologica`() {
        val resultado = calcular(
            pontos = listOf(
                /*
                 * Lista propositalmente fora de ordem:
                 *
                 * A ordem real correta deve ser:
                 * 08:00 -> 12:00 -> 13:05 -> 17:00
                 *
                 * A horaConsiderada antiga em 13:05 não pode influenciar
                 * o pareamento nem a ordenação do recálculo.
                 */
                ponto(
                    id = 3,
                    hora = "13:05",
                    horaConsiderada = "13:30"
                ),
                ponto(
                    id = 1,
                    hora = "08:00"
                ),
                ponto(
                    id = 4,
                    hora = "17:00"
                ),
                ponto(
                    id = 2,
                    hora = "12:00"
                )
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(
            LocalTime.of(13, 0),
            resultado.first { it.id == 3L }.horaConsiderada
        )

        assertTrue(
            resultado.first { it.id == 3L }.temAjusteTolerancia
        )

        assertEquals(
            1,
            resultado.count { it.temAjusteTolerancia }
        )
    }

    @Test
    fun `candidato mais proximo deve substituir tolerancia aplicada anteriormente`() {
        val estadoInicial = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "10:30"),
                ponto(3, "11:35"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(
            LocalTime.of(11, 30),
            estadoInicial.first { it.id == 3L }
                .horaConsiderada
        )

        val estadoPosterior = calcular(
            pontos = listOf(
                ponto(
                    id = 1,
                    hora = "08:00"
                ),
                ponto(
                    id = 2,
                    hora = "10:30"
                ),
                ponto(
                    id = 3,
                    hora = "11:35",
                    horaConsiderada = "11:30"
                ),
                ponto(
                    id = 4,
                    hora = "12:30"
                ),
                ponto(
                    id = 5,
                    hora = "13:40"
                ),
                ponto(
                    id = 6,
                    hora = "17:00"
                )
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        /*
         * O intervalo 12:30–13:40 está mais próximo da saída ideal.
         * O ajuste anterior deve ser removido e transferido ao novo retorno.
         */
        assertEquals(
            LocalTime.of(11, 35),
            estadoPosterior.first { it.id == 3L }
                .horaConsiderada
        )

        assertEquals(
            LocalTime.of(13, 30),
            estadoPosterior.first { it.id == 5L }
                .horaConsiderada
        )

        assertEquals(
            1,
            estadoPosterior.count {
                it.temAjusteTolerancia
            }
        )
    }

    @Test
    fun `intervalo fora da janela de duas horas nao deve receber tolerancia quando desativado`() {
        // Modo desativado (comportamento originalíssimo): o único par do dia
        // fica fora da janela de 120min do horário ideal (121min de distância),
        // então nem é identificado como almoço principal — sem tolerância.
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "07:00"),
                ponto(2, "09:59"),
                ponto(3, "11:04"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            toleranciaAplicadaPrimeiroIntervalo = false
        )

        assertEquals(
            LocalTime.of(11, 4),
            resultado.first { it.id == 3L }
                .horaConsiderada
        )

        assertFalse(
            resultado.first { it.id == 3L }
                .temAjusteTolerancia
        )
    }

    @Test
    fun `intervalo fora da janela de duas horas recebe tolerancia quando ativado`() {
        // Modo ativado (default): a janela de 120min deixa de restringir os
        // candidatos — o único par elegível do dia recebe o ajuste mesmo
        // estando fora da janela do horário ideal.
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "07:00"),
                ponto(2, "09:59"),
                ponto(3, "11:04"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            toleranciaAplicadaPrimeiroIntervalo = true
        )

        assertEquals(
            LocalTime.of(10, 59),
            resultado.first { it.id == 3L }
                .horaConsiderada
        )

        assertTrue(
            resultado.first { it.id == 3L }
                .temAjusteTolerancia
        )
    }

    @Test
    fun `limite de duas horas da janela deve ser inclusivo`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "07:00"),
                ponto(2, "10:00"),
                ponto(3, "11:05"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(
            LocalTime.of(11, 0),
            resultado.first { it.id == 3L }
                .horaConsiderada
        )
    }

    @Test
    fun `intervalo abaixo do minimo nunca deve receber tolerancia`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "12:50"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 20,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        assertEquals(
            LocalTime.of(12, 50),
            resultado.first { it.id == 3L }
                .horaConsiderada
        )

        assertFalse(
            resultado.first { it.id == 3L }
                .temAjusteTolerancia
        )
    }

    @Test
    fun `intervalo principal acima da tolerancia transfere ajuste para o proximo par elegivel`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "11:55"),
                ponto(3, "13:20"),
                ponto(4, "13:30"),
                ponto(5, "14:35"),
                ponto(6, "18:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        /*
         * 11:55–13:20 (85min) é o intervalo mais próximo do ideal, mas
         * excede a tolerância (limite 70min). O abono é transferido para a
         * pausa seguinte 13:30–14:35 (65min), que está dentro da tolerância.
         */
        assertEquals(
            "Almoço principal mantém a hora real, pois excedeu a tolerância.",
            LocalTime.of(13, 20),
            resultado.first { it.id == 3L }
                .horaConsiderada
        )
        assertFalse(
            resultado.first { it.id == 3L }
                .temAjusteTolerancia
        )

        assertEquals(
            "Pausa seguinte elegível deve receber o ajuste (13:30 + 60min).",
            LocalTime.of(14, 30),
            resultado.first { it.id == 5L }
                .horaConsiderada
        )
        assertTrue(
            resultado.first { it.id == 5L }
                .temAjusteTolerancia
        )

        assertEquals(
            "Apenas um ponto deve receber o ajuste no dia.",
            1,
            resultado.count {
                it.temAjusteTolerancia
            }
        )
    }

    @Test
    fun `intervalo principal acima da tolerancia sem par seguinte elegivel nao aplica ajuste`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "11:55"),
                ponto(3, "13:20"),
                ponto(4, "13:30"),
                ponto(5, "16:00"),
                ponto(6, "18:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        /*
         * 11:55–13:20 (85min) excede a tolerância (limite 70min). A pausa
         * seguinte 13:30–16:00 (150min) também excede o limite, então
         * nenhum ponto deve receber o ajuste no dia.
         */
        assertEquals(
            0,
            resultado.count {
                it.temAjusteTolerancia
            }
        )
    }

    @Test
    fun `intervalo principal acima da tolerancia com dois pares seguintes elegiveis escolhe o primeiro cronologico`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "11:55"),
                ponto(3, "13:20"),
                ponto(4, "13:30"),
                ponto(5, "14:35"),
                ponto(6, "15:00"),
                ponto(7, "16:08"),
                ponto(8, "18:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        /*
         * Almoço principal 11:55–13:20 (85min) excede a tolerância.
         * Duas pausas seguintes são elegíveis: 13:30–14:35 (65min) e
         * 15:00–16:08 (68min). Apenas a primeira pausa cronologicamente
         * elegível (a de 65min) deve receber o ajuste.
         */
        assertEquals(
            LocalTime.of(14, 30),
            resultado.first { it.id == 5L }
                .horaConsiderada
        )
        assertTrue(
            resultado.first { it.id == 5L }
                .temAjusteTolerancia
        )
        assertFalse(
            "A segunda pausa elegível não deve receber ajuste, apenas a primeira.",
            resultado.first { it.id == 7L }
                .temAjusteTolerancia
        )
        assertEquals(
            1,
            resultado.count {
                it.temAjusteTolerancia
            }
        )
    }

    @Test
    fun `sem horario ideal nao deve aplicar tolerancia automatica quando desativado`() {
        // Modo desativado: sem horário ideal, selecionar() não consegue
        // identificar o almoço principal com segurança -> sem tolerância.
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:05"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = null,
            toleranciaAplicadaPrimeiroIntervalo = false
        )

        assertEquals(
            LocalTime.of(13, 5),
            resultado.first { it.id == 3L }
                .horaConsiderada
        )

        assertFalse(
            resultado.first { it.id == 3L }
                .temAjusteTolerancia
        )
    }

    @Test
    fun `sem horario ideal aplica tolerancia ao primeiro elegivel cronologico quando ativado`() {
        // Modo ativado: sem horário ideal, aplica ao primeiro par elegível
        // cronologicamente (não há "mais próximo do ideal" para comparar).
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:05"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = null,
            toleranciaAplicadaPrimeiroIntervalo = true
        )

        assertEquals(
            LocalTime.of(13, 0),
            resultado.first { it.id == 3L }
                .horaConsiderada
        )

        assertTrue(
            resultado.first { it.id == 3L }
                .temAjusteTolerancia
        )
    }


    // ─────────────────────────────────────────────────────────────────────────
    // Dia 17/06/2026 (dados reais usados no chamado) — horários:
    // 08:20 entrada, 12:50 saída almoço, 13:50 volta almoço, 18:29 saída,
    // 19:39 entrada, 20:43 saída. Pausa 12:50–13:50 = 60min (exata no mínimo,
    // nunca elegível). Pausa 18:29–19:39 = 70min (elegível com min=60/tol=10).
    // ─────────────────────────────────────────────────────────────────────────

    private val dataCaso17Junho = LocalDate.of(2026, 6, 17)

    private fun pontoDoCaso17Junho(
        id: Long,
        hora: String,
        horaConsiderada: String? = null
    ): Ponto {
        val horaReal = LocalTime.parse(hora)
        return Ponto(
            id = id,
            empregoId = 1L,
            dataHora = LocalDateTime.of(dataCaso17Junho, horaReal),
            horaConsiderada = horaConsiderada
                ?.let(LocalTime::parse)
                ?: horaReal
        )
    }

    @Test
    fun `dia 17 de junho de 2026 desativado nao aplica ajuste pois almoco exato nao excede e nao ha busca`() {
        val resultado = calcular(
            pontos = listOf(
                pontoDoCaso17Junho(1, "08:20"),
                pontoDoCaso17Junho(2, "12:50"),
                pontoDoCaso17Junho(3, "13:50"),
                pontoDoCaso17Junho(4, "18:29"),
                pontoDoCaso17Junho(id = 5, hora = "19:39", horaConsiderada = "19:29"),
                pontoDoCaso17Junho(6, "20:43")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            toleranciaAplicadaPrimeiroIntervalo = false
        )

        assertEquals(
            LocalTime.of(13, 50),
            resultado.first { it.id == 3L }.horaConsiderada
        )

        assertEquals(
            "Sem busca em outras pausas quando desativado: hora considerada antiga é limpa.",
            LocalTime.of(19, 39),
            resultado.first { it.id == 5L }.horaConsiderada
        )

        assertFalse(
            resultado.first { it.id == 5L }.temAjusteTolerancia
        )

        assertEquals(
            0,
            resultado.count { it.temAjusteTolerancia }
        )
    }

    @Test
    fun `dia 17 de junho de 2026 ativado aplica ajuste na pausa da noite reproduzindo o sistema da empresa`() {
        val resultado = calcular(
            pontos = listOf(
                pontoDoCaso17Junho(1, "08:20"),
                pontoDoCaso17Junho(2, "12:50"),
                pontoDoCaso17Junho(3, "13:50"),
                pontoDoCaso17Junho(4, "18:29"),
                pontoDoCaso17Junho(5, "19:39"),
                pontoDoCaso17Junho(6, "20:43")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            toleranciaAplicadaPrimeiroIntervalo = true
        )

        assertEquals(
            "Almoço 12:50-13:50 é exato no mínimo, não elegível.",
            LocalTime.of(13, 50),
            resultado.first { it.id == 3L }.horaConsiderada
        )
        assertFalse(resultado.first { it.id == 3L }.temAjusteTolerancia)

        assertEquals(
            "Pausa 18:29-19:39 (70min) é a única elegível do dia e recebe o ajuste (18:29 + 60min).",
            LocalTime.of(19, 29),
            resultado.first { it.id == 5L }.horaConsiderada
        )
        assertTrue(resultado.first { it.id == 5L }.temAjusteTolerancia)

        assertEquals(
            1,
            resultado.count { it.temAjusteTolerancia }
        )
    }

}
