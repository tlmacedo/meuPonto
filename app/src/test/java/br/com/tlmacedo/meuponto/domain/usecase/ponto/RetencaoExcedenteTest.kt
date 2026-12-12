package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * CHM-20261130-3F748AF8 (C-07): ponto único do teto diário e retenção derivada.
 *
 * Dia de referência: 15/10/2026, carga 492 (8h12), teto 600, virada de meia-noite.
 * A regra por categoria é uma hipótese NÃO confirmada; o padrão do sistema é GLOBAL.
 */
class RetencaoExcedenteTest {

    private val carga = 492
    private val teto = 600
    private val d15 = LocalDate.of(2026, 10, 15)
    private val d16 = LocalDate.of(2026, 10, 16)

    private fun p(dia: LocalDate, hora: String): Ponto {
        val h = LocalTime.parse(hora)
        return Ponto(
            empregoId = 1L, dataHora = LocalDateTime.of(dia, h), horaConsiderada = h, data = d15
        )
    }

    /** 08:23-12:27 e [volta]-00:33 (dia seguinte). */
    private fun pontos(volta: String) = listOf(
        p(d15, "08:23"), p(d15, "12:27"), p(d15, volta), p(d16, "00:33")
    )

    private fun versao(
        excedente: Boolean,
        modo: ModoLimiteExcedente,
        tolerancia: Int,
        tetoDia: Int = teto,
        horaNoturnaSeg: Int = 3150
    ) =
        VersaoJornada(
            id = 1L, empregoId = 1L, dataInicio = LocalDate.of(2026, 9, 1),
            intervaloMinimoAlmocoMinutos = 60, toleranciaRetornoIntervaloMinutos = tolerancia,
            cargaHorariaDiariaMinutos = carga, acrescimoMinutosDiasPontes = 0,
            jornadaMaximaDiariaMinutos = tetoDia, horaNoturnaSegundos = horaNoturnaSeg,
            excedenteJornadaNaoContabilizaBanco = excedente, modoLimiteExcedente = modo
        )

    private fun horario(v: VersaoJornada) = HorarioDiaSemana(
        id = 1L, empregoId = 1L, versaoJornadaId = v.id,
        diaSemana = DiaSemana.fromJavaDayOfWeek(d15.dayOfWeek), ativo = true,
        cargaHorariaMinutos = carga, intervaloMinimoMinutos = 60
    )

    private fun contexto(v: VersaoJornada) = ContextoJornadaDia(
        empregoId = 1L, data = d15, diaSemana = DiaSemana.fromJavaDayOfWeek(d15.dayOfWeek),
        emprego = mockk<Emprego>(relaxed = true),
        configuracaoEmprego = mockk<ConfiguracaoEmprego>(relaxed = true),
        versaoJornada = v, horarioDiaSemana = horario(v),
        jornadaDoDiaMinutos = carga, acrescimoDiasPontesMinutos = 0,
        intervaloMinimoMinutos = 60, toleranciaVoltaIntervaloMinutos = v.toleranciaRetornoIntervaloMinutos,
        turnoMaximoMinutos = 360, jornadaMaximaDiariaMinutos = v.jornadaMaximaDiariaMinutos,
        intervaloMinimoInterjornadaMinutos = 660,
        excedenteJornadaNaoContabilizaBanco = v.excedenteJornadaNaoContabilizaBanco,
        toleranciaAplicadaPrimeiroIntervalo = true,
        modoLimiteExcedente = v.modoLimiteExcedente,
        noturnoInicioMin = v.noturnoInicioMin, noturnoFimMin = v.noturnoFimMin,
        horaNoturnaSegundos = v.horaNoturnaSegundos,
        entradaIdeal = null, saidaIntervaloIdeal = null, voltaIntervaloIdeal = null, saidaIdeal = null
    )

    private val obter = ObterResumoDiaCompletoUseCase(
        pontoRepository = mockk(), ausenciaRepository = mockk(), feriadoRepository = mockk(),
        calcularMetadataFeriasUseCase = mockk(), obterContextoJornadaDiaUseCase = mockk()
    )

    private fun resumo(
        volta: String,
        modo: ModoLimiteExcedente = ModoLimiteExcedente.GLOBAL,
        excedente: Boolean = true,
        tolerancia: Int = 0
    ) = obter.invokeComDados(
        data = d15, pontos = pontos(volta), ausencias = emptyList(),
        cargaHorariaBasePadrao = carga,
        contextoJornadaDia = contexto(versao(excedente, modo, tolerancia))
    )

    @Test
    fun `por_categoria_15_10_credito_216_retido_213`() {
        val r = resumo("13:38", ModoLimiteExcedente.POR_CATEGORIA)
        assertEquals(899, r.horasTrabalhadasMinutos)
        assertEquals(708, r.horasTrabalhadasParaSaldoMinutos)
        assertEquals(216, r.saldoDiaMinutos)
        assertEquals(213, r.retidoMinutos)
    }

    @Test
    fun `por_categoria_15_10_com_tolerancia_retido_224`() {
        // Volta real 13:37 (pausa 70) com tolerância 10: considerada 13:27 -> 910 min.
        val r = resumo("13:37", ModoLimiteExcedente.POR_CATEGORIA, tolerancia = 10)
        assertEquals(910, r.horasTrabalhadasMinutos)
        assertEquals(224, r.retidoMinutos)
    }

    @Test
    fun `global_retido_igual_excedente`() {
        val r = resumo("13:27")
        assertEquals(910, r.horasTrabalhadasMinutos)
        assertEquals(108, r.saldoDiaMinutos)
        assertEquals(310, r.retidoMinutos)
    }

    @Test
    fun `flag_desligada_nao_retem`() {
        val r = resumo("13:27", excedente = false)
        assertEquals(0, r.retidoMinutos)
        assertEquals(910, r.horasTrabalhadasParaSaldoMinutos)
        assertEquals(418, r.saldoDiaMinutos)
    }

    @Test
    fun `card_e_banco_mostram_o_mesmo_valor`() {
        val r = resumo("13:27")
        val card = CalculoResumoVisualDiaUseCase.saldoDiaVisualMinutos(
            temTurnoAberto = false,
            horasTrabalhadasVisualMinutos = 910,
            horasTrabalhadasConsolidadasMinutos = r.horasTrabalhadasParaSaldoMinutos,
            tempoAbonadoMinutos = r.tempoAbonadoMinutos,
            cargaHorariaEfetivaMinutos = r.cargaHorariaEfetivaMinutos
        )
        assertEquals(r.saldoDiaMinutos, card)
    }

    @Test
    fun `card_com_turno_aberto_aplica_o_mesmo_teto`() {
        val card = CalculoResumoVisualDiaUseCase.saldoDiaVisualMinutos(
            temTurnoAberto = true,
            horasTrabalhadasVisualMinutos = 700,
            horasTrabalhadasConsolidadasMinutos = 0,
            tempoAbonadoMinutos = 0,
            cargaHorariaEfetivaMinutos = carga,
            limiteParaSaldoMinutos = teto
        )
        assertEquals(108, card)
    }

    @Test
    fun `banco_usa_valor_capado_em_por_categoria`() = runTest {
        val pontoRepo = mockk<PontoRepository>(relaxed = true)
        val versaoRepo = mockk<VersaoJornadaRepository>(relaxed = true)
        val horarioRepo = mockk<HorarioDiaSemanaRepository>(relaxed = true)
        val empregoRepo = mockk<EmpregoRepository>(relaxed = true)
        val configRepo = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
        val v = versao(true, ModoLimiteExcedente.POR_CATEGORIA, 0)
        coEvery { versaoRepo.buscarVigente(1L) } returns v
        coEvery { versaoRepo.buscarPorEmprego(1L) } returns listOf(v)
        coEvery { empregoRepo.buscarPorId(1L) } returns mockk<Emprego>(relaxed = true)
        coEvery { configRepo.buscarPorEmpregoId(1L) } returns mockk<ConfiguracaoEmprego>(relaxed = true)
        coEvery { horarioRepo.buscarPorVersaoJornada(1L) } returns listOf(horario(v))
        coEvery { pontoRepo.buscarPorEmpregoEPeriodo(1L, d15, d15) } returns pontos("13:38")
        val banco = CalcularBancoHorasUseCase(
            pontoRepository = pontoRepo,
            fechamentoPeriodoRepository = mockk<FechamentoPeriodoRepository>(relaxed = true),
            ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true),
            ausenciaRepository = mockk<AusenciaRepository>(relaxed = true),
            feriadoRepository = mockk<FeriadoRepository>(relaxed = true),
            versaoJornadaRepository = versaoRepo,
            empregoRepository = empregoRepo,
            configuracaoEmpregoRepository = configRepo,
            horarioDiaSemanaRepository = horarioRepo,
            obterResumoDiaCompletoUseCase = obter,
            eventoBancoHorasRepository = mockk<EventoBancoHorasRepository>(relaxed = true)
        )
        val resultado = banco.calcularParaPeriodo(1L, d15, d15)
        // POR_CATEGORIA credita +216 (e não +108 do modo GLOBAL): os novos campos chegaram ao banco.
        assertEquals(216L, resultado.saldoTotal.toMinutes())
    }

    private fun pontosSimples() = listOf(
        p(d15, "08:00"), p(d15, "12:00"), p(d15, "13:00"), p(d15, "20:40")
    )

    @Test
    fun `global_teto_menor_que_carga_identico_ao_antigo`() {
        // 700 min, carga 492, teto 400 < carga: legado = min(700, 400) -> saldo -92; retido só o que passa da carga (208).
        val r = obter.invokeComDados(
            data = d15, pontos = pontosSimples(), ausencias = emptyList(),
            cargaHorariaBasePadrao = carga,
            contextoJornadaDia = contexto(versao(true, ModoLimiteExcedente.GLOBAL, 0, tetoDia = 400))
        )
        assertEquals(700, r.horasTrabalhadasMinutos)
        assertEquals(400, r.horasTrabalhadasParaSaldoMinutos)
        assertEquals(-92, r.saldoDiaMinutos)
        assertEquals(208, r.retidoMinutos)
    }

    @Test
    fun `por_categoria_com_parametro_invalido_nao_quebra_e_usa_legado`() {
        val r = obter.invokeComDados(
            data = d15, pontos = pontos("13:27"), ausencias = emptyList(),
            cargaHorariaBasePadrao = carga,
            contextoJornadaDia = contexto(
                versao(true, ModoLimiteExcedente.POR_CATEGORIA, 0, horaNoturnaSeg = 0)
            )
        )
        assertEquals(108, r.saldoDiaMinutos)
        assertEquals(310, r.retidoMinutos)
    }
}
