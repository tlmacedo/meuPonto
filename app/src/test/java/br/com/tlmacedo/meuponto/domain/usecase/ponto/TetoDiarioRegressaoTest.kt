package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoDiaUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * CHM-20261130-3F748AF8 (C-07): rede de segurança do teto diário (jornada máxima).
 *
 * Congela o comportamento ATUAL, antes de o teto passar a ser decidido por
 * ClassificarHorasDiaUseCase. Com excedenteJornadaNaoContabilizaBanco ligado,
 * jornada máxima 600 e carga 492 (8h12), o dia 15/10/2026 (910 min, virada de
 * meia-noite) soma +108 no banco. O cálculo do teto vive em três lugares:
 * CalcularSaldoDiaUseCase, ObterResumoDiaCompletoUseCase e
 * CalculoResumoVisualDiaUseCase (card da Home, que ainda NÃO aplica o teto).
 */
class TetoDiarioRegressaoTest {

    private val carga = 492
    private val teto = 600

    private val d14 = LocalDate.of(2026, 10, 14)
    private val d15 = LocalDate.of(2026, 10, 15)
    private val d16 = LocalDate.of(2026, 10, 16)

    private fun p(competencia: LocalDate, dia: LocalDate, hora: String): Ponto {
        val h = LocalTime.parse(hora)
        return Ponto(
            empregoId = 1L,
            dataHora = LocalDateTime.of(dia, h),
            horaConsiderada = h,
            data = competencia
        )
    }

    /** 15/10: 08:23-12:27 e 13:27-00:33 (dia seguinte) = 244 + 666 = 910 min. */
    private fun pontos1510() = listOf(
        p(d15, d15, "08:23"), p(d15, d15, "12:27"),
        p(d15, d15, "13:27"), p(d15, d16, "00:33")
    )

    /** 14/10: 08:02-13:19 e 14:19-17:24 = 317 + 185 = 502 min. */
    private fun pontos1410() = listOf(
        p(d14, d14, "08:02"), p(d14, d14, "13:19"),
        p(d14, d14, "14:19"), p(d14, d14, "17:24")
    )

    /** 16/10: 11:55-14:04 e [volta]-19:48; com volta 15:04 = 129 + 284 = 413 min. */
    private fun pontos1610(volta: String = "15:04") = listOf(
        p(d16, d16, "11:55"), p(d16, d16, "14:04"),
        p(d16, d16, volta), p(d16, d16, "19:48")
    )

    private fun versao(
        excedente: Boolean = true,
        tolerancia: Int = 10
    ) = VersaoJornada(
        id = 1L,
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 9, 1),
        intervaloMinimoAlmocoMinutos = 60,
        toleranciaRetornoIntervaloMinutos = tolerancia,
        cargaHorariaDiariaMinutos = carga,
        acrescimoMinutosDiasPontes = 0,
        jornadaMaximaDiariaMinutos = teto,
        excedenteJornadaNaoContabilizaBanco = excedente
    )

    // ── CalcularSaldoDiaUseCase (caminho persistido, com teto) ──────────────

    private fun saldoDia(data: LocalDate, pontos: List<Ponto>, excedente: Boolean = true): Long {
        val pontoRepo = mockk<PontoRepository>()
        val versaoRepo = mockk<VersaoJornadaRepository>()
        val horarioRepo = mockk<HorarioDiaSemanaRepository>()
        val v = versao(excedente)
        coEvery { pontoRepo.buscarPorEmpregoEData(1L, data) } returns pontos
        coEvery { versaoRepo.buscarPorEmpregoEData(1L, data) } returns v
        coEvery { horarioRepo.buscarPorVersaoEDia(any(), any()) } returns null
        coEvery { horarioRepo.buscarPorEmpregoEDia(any(), any()) } returns null
        var resultado = 0L
        runTest {
            resultado = CalcularSaldoDiaUseCase(pontoRepo, versaoRepo, horarioRepo)(1L, data).saldoMinutos
        }
        return resultado
    }

    @Test
    fun `calcularSaldoDia_15_10_BUG_C37_valor_errado_congelado`() {
        // DEFEITO CONHECIDO (C-37, CHM-20261130-3F748AF8): este valor está ERRADO.
        // O saldo correto do dia seria SALDO_CORRETO_ESPERADO_C37 (+108), como o banco
        // já conta via ObterResumoDiaCompleto. Causa: CalcularSaldoDiaUseCase calcula o
        // trabalhado por aritmética de LocalTime e ignora a virada de meia-noite, então
        // 13:27 -> 00:33 vira -774 min (244 - 774 = -530; -530 - 492 = -1022).
        // Congelado só para a correção do C-37 inverter a expectativa para o valor correto.
        val SALDO_ATUAL_ERRADO_C37 = -1022L
        @Suppress("UNUSED_VARIABLE")
        val SALDO_CORRETO_ESPERADO_C37 = 108L
        assertEquals(SALDO_ATUAL_ERRADO_C37, saldoDia(d15, pontos1510()))
    }

    @Test
    fun `calcularSaldoDia_global_14_10_inalterado`() {
        assertEquals(10L, saldoDia(d14, pontos1410()))
    }

    @Test
    fun `calcularSaldoDia_global_16_10_inalterado`() {
        assertEquals(-79L, saldoDia(d16, pontos1610()))
    }

    @Test
    fun `calcularSaldoDia_flag_desligada_so_guarda_vazamento_de_flag`() {
        // 502 min < teto: NÃO prova o teto; só garante que a flag não vaza em dia abaixo dele.
        // O caso de 910 min não é expressável aqui (defeito C-37 acima).
        assertEquals(10L, saldoDia(d14, pontos1410(), excedente = false))
    }

    // ── ObterResumoDiaCompletoUseCase (alimenta o banco) ────────────────────

    // mockk() estrito basta: invokeComDados não usa nenhum destes colaboradores.
    private val obter = ObterResumoDiaCompletoUseCase(
        pontoRepository = mockk(),
        ausenciaRepository = mockk(),
        feriadoRepository = mockk(),
        calcularMetadataFeriasUseCase = mockk(),
        obterContextoJornadaDiaUseCase = mockk()
    )

    private fun contexto(
        data: LocalDate,
        excedente: Boolean = true,
        tolerancia: Int = 10
    ): ContextoJornadaDia {
        val v = versao(excedente, tolerancia)
        val dia = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek)
        val horario = HorarioDiaSemana(
            id = 1L, empregoId = 1L, versaoJornadaId = v.id, diaSemana = dia, ativo = true,
            cargaHorariaMinutos = carga,
            entradaIdeal = LocalTime.of(8, 0), saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0), saidaIdeal = LocalTime.of(17, 0),
            intervaloMinimoMinutos = 60
        )
        return ContextoJornadaDia(
            empregoId = 1L, data = data, diaSemana = dia,
            emprego = mockk<Emprego>(relaxed = true),
            configuracaoEmprego = mockk<ConfiguracaoEmprego>(relaxed = true),
            versaoJornada = v, horarioDiaSemana = horario,
            jornadaDoDiaMinutos = carga, acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = 60, toleranciaVoltaIntervaloMinutos = tolerancia,
            turnoMaximoMinutos = 360, jornadaMaximaDiariaMinutos = teto,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = excedente,
            toleranciaAplicadaPrimeiroIntervalo = true,
            entradaIdeal = LocalTime.of(8, 0), saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0), saidaIdeal = LocalTime.of(17, 0)
        )
    }

    private fun resumo(
        data: LocalDate,
        pontos: List<Ponto>,
        excedente: Boolean = true,
        tolerancia: Int = 10
    ) = obter.invokeComDados(
        data = data,
        pontos = pontos,
        ausencias = emptyList(),
        cargaHorariaBasePadrao = carga,
        contextoJornadaDia = contexto(data, excedente, tolerancia)
    )

    @Test
    fun `obterResumo_global_15_10_banco_soma_1h48`() {
        val r = resumo(d15, pontos1510())
        assertEquals(910, r.horasTrabalhadasMinutos) // bruto, sem teto
        assertEquals(108, r.saldoDiaMinutos)
    }

    @Test
    fun `obterResumo_global_14_10_inalterado`() {
        assertEquals(10, resumo(d14, pontos1410()).saldoDiaMinutos)
    }

    @Test
    fun `obterResumo_global_16_10_inalterado`() {
        assertEquals(-79, resumo(d16, pontos1610()).saldoDiaMinutos)
    }

    @Test
    fun `obterResumo_global_16_10_volta_real_1514_com_tolerancia_10`() {
        // Caso real do dono: volta REAL 15:14, tolerância 10 min -> considerada 15:04 -> -79.
        assertEquals(-79, resumo(d16, pontos1610("15:14"), tolerancia = 10).saldoDiaMinutos)
    }

    @Test
    fun `obterResumo_global_16_10_sem_tolerancia`() {
        // Volta às 15:14 e tolerância de retorno zerada: 129 + 274 = 403 -> -89.
        assertEquals(-89, resumo(d16, pontos1610("15:14"), tolerancia = 0).saldoDiaMinutos)
    }

    @Test
    fun `obterResumo_flag_desligada_nao_capa`() {
        assertEquals(418, resumo(d15, pontos1510(), excedente = false).saldoDiaMinutos)
    }

    // ── C-07 ────────────────────────────────────────────────────────────────

    @Test
    fun `c07_card_da_home_diverge_do_banco_no_dia_acima_do_teto`() {
        // ATENÇÃO: este teste documenta o comportamento ATUAL (com bug, C-07,
        // CHM-20261130-3F748AF8). O card da Home usa o bruto sem teto e mostra
        // +6h58 (418), enquanto o banco conta +1h48 (108) no mesmo dia.
        // A Task 5 vai inverter a expectativa abaixo para 108.
        val card = CalculoResumoVisualDiaUseCase.saldoDiaVisualMinutos(
            temTurnoAberto = false,
            horasTrabalhadasVisualMinutos = 910,
            horasTrabalhadasConsolidadasMinutos = 910,
            tempoAbonadoMinutos = 0,
            cargaHorariaEfetivaMinutos = carga
        )
        assertEquals(418, card)
        assertEquals(108, resumo(d15, pontos1510()).saldoDiaMinutos) // banco
    }
}
