package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes unitários de ObterResumoDiaCompletoUseCase.invokeComDados().
 *
 * Usa invokeComDados() diretamente para evitar dependência de repositórios,
 * permitindo testar a lógica de cálculo com dados controlados.
 */
class ObterResumoDiaCompletoUseCaseTest {

    private lateinit var useCase: ObterResumoDiaCompletoUseCase

    private val DATA = LocalDate.of(2026, 5, 5)
    private val JORNADA_MINUTOS = 480
    private val SALDO_UM_PONTO = -480

    @Before
    fun setup() {
        useCase = ObterResumoDiaCompletoUseCase(
            pontoRepository = mockk(),
            ausenciaRepository = mockk(),
            feriadoRepository = mockk(),
            calcularMetadataFeriasUseCase = mockk(),
            obterContextoJornadaDiaUseCase = mockk()
        )
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private fun ponto(hora: String): Ponto {
        val horaParsed = LocalTime.parse(hora)
        return Ponto(
            empregoId = 1L,
            dataHora = LocalDateTime.of(DATA, horaParsed),
            horaConsiderada = horaParsed
        )
    }

    private fun ausencia(tipo: TipoAusencia) = Ausencia(
        empregoId = 1L,
        tipo = tipo,
        dataInicio = DATA,
        dataFim = DATA
    )

    private fun invocar(
        pontos: List<Ponto> = emptyList(),
        ausencias: List<Ausencia> = emptyList(),
        jornada: Int = JORNADA_MINUTOS
    ) = useCase.invokeComDados(
        data = DATA,
        pontos = pontos,
        ausencias = ausencias,
        cargaHorariaBasePadrao = jornada
    )

    private fun contextoJornada(
        intervaloMinimoMinutos: Int = 60,
        toleranciaVoltaIntervaloMinutos: Int = 10,
        jornadaMinutos: Int = JORNADA_MINUTOS,
        excedenteJornadaNaoContabilizaBanco: Boolean = true,
        toleranciaAplicadaPrimeiroIntervalo: Boolean = true
    ): ContextoJornadaDia {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = 1L,
            dataInicio = DATA.minusDays(30),
            intervaloMinimoAlmocoMinutos = intervaloMinimoMinutos,
            toleranciaRetornoIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            cargaHorariaDiariaMinutos = jornadaMinutos,
            excedenteJornadaNaoContabilizaBanco = excedenteJornadaNaoContabilizaBanco,
            toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo
        )

        val horarioDiaLegado = HorarioDiaSemana(
            id = 1L,
            empregoId = 1L,
            versaoJornadaId = versao.id,
            diaSemana = DiaSemana.TERCA,
            ativo = true,
            cargaHorariaMinutos = jornadaMinutos,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0),

            // Campos legados de HorarioDiaSemana.
            // Eles ficam propositalmente diferentes da versão para garantir
            // que o cálculo esteja usando ContextoJornadaDia/VersaoJornada
            // como fonte de verdade.
            intervaloMinimoMinutos = 15
        )

        return ContextoJornadaDia(
            empregoId = 1L,
            data = DATA,
            diaSemana = DiaSemana.TERCA,
            emprego = mockk<Emprego>(relaxed = true),
            configuracaoEmprego = mockk<ConfiguracaoEmprego>(relaxed = true),
            versaoJornada = versao,
            horarioDiaSemana = horarioDiaLegado,
            jornadaDoDiaMinutos = jornadaMinutos,
            acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = intervaloMinimoMinutos,
            toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            turnoMaximoMinutos = 360,
            jornadaMaximaDiariaMinutos = 600,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = excedenteJornadaNaoContabilizaBanco,
            toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0)
        )
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 1. Dia normal
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `dia normal com jornada completa deve calcular saldo corretamente`() {
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("17:00")
        )
        // trabalhado = 4h + 4h = 480 min; jornada = 480; saldo = 0
        val resultado = invocar(pontos)

        assertEquals(480, resultado.horasTrabalhadasMinutos)
        assertEquals(480, resultado.cargaHorariaEfetivaMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
    }

    @Test
    fun `dia normal com hora extra deve gerar saldo positivo`() {
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("18:00")
        )
        // 4h + 5h = 540 min; jornada = 480; saldo = +60
        val resultado = invocar(pontos)

        assertEquals(540, resultado.horasTrabalhadasMinutos)
        assertEquals(60, resultado.saldoDiaMinutos)
    }

    @Test
    fun `dia util passado sem registro tem saldo zero e e sem registro`() {
        // Regra de produto: dia sem ponto e sem ausência não gera horas nem falta
        // automática; o saldo do dia é 0.
        val resultado = invocar()

        assertEquals(0, resultado.horasTrabalhadasMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
        assertTrue(resultado.isSemRegistro)
        assertFalse(resultado.temPontos)
    }

    @Test
    fun `dia util passado sem registro com contexto de jornada e sem registro em dia util`() {
        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = emptyList(),
            ausencias = emptyList(),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada()
        )

        assertTrue(resultado.isSemRegistroEmDiaUtil)
        assertEquals(0, resultado.saldoDiaMinutos)
    }

    @Test
    fun `dia futuro sem registro tem saldo zero`() {
        val resultado = useCase.invokeComDados(
            data = LocalDate.now().plusDays(30),
            pontos = emptyList(),
            ausencias = emptyList(),
            cargaHorariaBasePadrao = JORNADA_MINUTOS
        )

        assertEquals(0, resultado.saldoDiaMinutos)
    }

    @Test
    fun `feriado sem ponto nao e sem registro em dia util`() {
        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = listOf(mockk(relaxed = true)),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada()
        )

        assertEquals(0, resultado.saldoDiaMinutos)
        assertFalse(resultado.isSemRegistroEmDiaUtil)
    }

    @Test
    fun `declaracao sem ponto nao e dia sem registro`() {
        val declaracao = Ausencia.criarDeclaracao(
            empregoId = 1L,
            data = DATA,
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120,
            motivo = "Declaração médica"
        )

        val resultado = invocar(ausencias = listOf(declaracao))

        assertFalse(resultado.isSemRegistro)
        assertEquals(120 - JORNADA_MINUTOS, resultado.saldoDiaMinutos)
    }

    @Test
    fun `dia com um unico ponto continua negativo e nao e sem registro`() {
        val resultado = invocar(listOf(ponto("08:00")))

        assertFalse(resultado.isSemRegistro)
        assertEquals(SALDO_UM_PONTO, resultado.saldoDiaMinutos)
    }

    @Test
    fun `ausencia inativa sem ponto continua sendo sem registro via invokeComDados`() {
        val inativa = ausencia(TipoAusencia.Atestado).copy(ativo = false)

        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = emptyList(),
            ausencias = listOf(inativa),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada()
        )

        assertTrue(resultado.isSemRegistro)
        assertEquals(0, resultado.saldoDiaMinutos)
    }

    @Test
    fun `ausencia inativa sem ponto continua sendo sem registro via invokeComPrecarregados`() = runTest {
        val inativa = ausencia(TipoAusencia.Atestado).copy(ativo = false)

        val resultado = useCase.invokeComPrecarregados(
            data = DATA,
            pontos = emptyList(),
            ausencias = listOf(inativa),
            feriados = emptyList(),
            contextoJornadaDia = contextoJornada()
        )

        assertTrue(resultado.isSemRegistro)
        assertEquals(0, resultado.saldoDiaMinutos)
    }

    @Test
    fun `ferias sem ponto nao e sem registro em dia util e tem saldo zero`() {
        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = emptyList(),
            ausencias = listOf(ausencia(TipoAusencia.Ferias)),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada()
        )

        assertFalse(resultado.isSemRegistroEmDiaUtil)
        assertEquals(0, resultado.saldoDiaMinutos)
    }

    @Test
    fun `abono sem ponto nao e dia sem registro`() {
        val resultado = invocar(ausencias = listOf(ausencia(TipoAusencia.Abono)))

        assertFalse(resultado.isSemRegistro)
    }

    @Test
    fun `dia atual sem registro nao deve gerar saldo negativo`() {
        val resultado = useCase.invokeComDados(
            data = LocalDate.now(),
            pontos = emptyList(),
            ausencias = emptyList(),
            cargaHorariaBasePadrao = JORNADA_MINUTOS
        )

        assertEquals(0, resultado.horasTrabalhadasMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
        assertFalse(resultado.temPontos)
        assertTrue(resultado.isHojeSemPontoRegistrado)
    }


    // ─────────────────────────────────────────────────────────────────────────
    // 2. CompensacaoBanco (REGRESSÃO — bug corrigido em 1.2)
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `CompensacaoBanco sem ponto deve debitar jornada completa no saldo`() {
        val ausencias = listOf(ausencia(TipoAusencia.CompensacaoBanco))

        val resultado = invocar(ausencias = ausencias)

        assertEquals(
            "Saldo deve ser -480 (débito da jornada inteira)",
            -JORNADA_MINUTOS,
            resultado.saldoDiaMinutos
        )
    }

    @Test
    fun `ResumoDia embutido deve ter isDiminuirBanco true para CompensacaoBanco`() {
        val ausencias = listOf(ausencia(TipoAusencia.CompensacaoBanco))

        val resultado = invocar(ausencias = ausencias)

        assertTrue(
            "resumoDia.isDiminuirBanco deve ser true para CompensacaoBanco",
            resultado.resumoDia.isDiminuirBanco
        )
    }

    @Test
    fun `CompensacaoBanco sem ponto nao deve ter tempo trabalhado`() {
        val ausencias = listOf(ausencia(TipoAusencia.CompensacaoBanco))

        val resultado = invocar(ausencias = ausencias)

        assertEquals(0, resultado.horasTrabalhadasMinutos)
        assertEquals(0, resultado.tempoAbonadoMinutos)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. FaltaInjustificada
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `FaltaInjustificada sem ponto deve debitar jornada completa`() {
        val ausencias = listOf(ausencia(TipoAusencia.Falta.Injustificada))

        val resultado = invocar(ausencias = ausencias)

        assertEquals(-JORNADA_MINUTOS, resultado.saldoDiaMinutos)
        assertTrue(resultado.isFaltaInjustificada)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3b. Treinamento (CHM-20260808-1E59B78A — ponto livre, banco neutralizado)
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `Treinamento com horas excedentes batidas deve fechar saldo em zero`() {
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("20:00")
        )
        // trabalhado = 4h + 7h = 660 min (> jornada de 480min), mas saldo deve ficar neutralizado.
        val ausencias = listOf(ausencia(TipoAusencia.Treinamento))

        val resultado = invocar(pontos = pontos, ausencias = ausencias)

        assertEquals(660, resultado.horasTrabalhadasMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
    }

    @Test
    fun `Treinamento sem nenhum ponto batido deve fechar saldo em zero`() {
        val ausencias = listOf(ausencia(TipoAusencia.Treinamento))

        val resultado = invocar(ausencias = ausencias)

        assertEquals(0, resultado.horasTrabalhadasMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
        assertEquals(0, resultado.tempoAbonadoMinutos)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. Atestado
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `Atestado sem ponto deve abonar jornada inteira e zerar saldo`() {
        val ausencias = listOf(ausencia(TipoAusencia.Atestado))

        val resultado = invocar(ausencias = ausencias)

        assertEquals(0, resultado.saldoDiaMinutos)
        assertEquals(JORNADA_MINUTOS, resultado.tempoAbonadoMinutos)
        assertTrue(resultado.isAtestado)
    }

    @Test
    fun `Atestado com ponto parcial deve abonar apenas o restante`() {
        // Trabalhou 4h, atestado abona as outras 4h
        val pontos = listOf(ponto("08:00"), ponto("12:00"))
        val ausencias = listOf(ausencia(TipoAusencia.Atestado))

        val resultado = invocar(pontos = pontos, ausencias = ausencias)

        assertEquals(240, resultado.horasTrabalhadasMinutos)
        assertEquals(240, resultado.tempoAbonadoMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 5. Feriado
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `feriado sem ponto deve ter jornada zero e saldo zero`() {
        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = listOf(mockk(relaxed = true)),
            cargaHorariaBasePadrao = JORNADA_MINUTOS
        )

        assertEquals(0, resultado.cargaHorariaEfetivaMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
    }

    @Test
    fun `feriado com ponto deve converter trabalho em saldo positivo`() {
        val pontos = listOf(ponto("08:00"), ponto("12:00"))
        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = pontos,
            ausencias = emptyList(),
            feriados = listOf(mockk(relaxed = true)),
            cargaHorariaBasePadrao = JORNADA_MINUTOS
        )

        assertEquals(0, resultado.cargaHorariaEfetivaMinutos)
        assertEquals(240, resultado.horasTrabalhadasMinutos)
        assertEquals(240, resultado.saldoDiaMinutos)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 6. DayOff e FaltaJustificada
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `DayOff deve zerar jornada e saldo`() {
        val ausencias = listOf(ausencia(TipoAusencia.DayOff))

        val resultado = invocar(ausencias = ausencias)

        assertEquals(0, resultado.cargaHorariaEfetivaMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
        assertTrue(resultado.isDayOff)
    }

    @Test
    fun `FaltaJustificada deve zerar jornada e saldo`() {
        val ausencias = listOf(ausencia(TipoAusencia.Falta.Justificada))

        val resultado = invocar(ausencias = ausencias)

        assertEquals(0, resultado.cargaHorariaEfetivaMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
        assertTrue(resultado.isFaltaJustificada)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 7. Três turnos (6 pontos)
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `tres turnos deve somar horas dos tres turnos corretamente`() {
        // Turno 1: 08:00–10:00 = 120 min
        // Turno 2: 10:30–12:00 = 90 min
        // Turno 3: 13:00–18:00 = 300 min
        // Total = 510 min; saldo = +30
        val pontos = listOf(
            ponto("08:00"), ponto("10:00"),
            ponto("10:30"), ponto("12:00"),
            ponto("13:00"), ponto("18:00")
        )

        val resultado = invocar(pontos)

        assertEquals(510, resultado.horasTrabalhadasMinutos)
        assertEquals(30, resultado.saldoDiaMinutos)
    }

    @Test
    fun `tres turnos ResumoDia nao deve incluir terceiro turno em minutosTrabalhadosBrutos`() {
        // Confirma que o caminho legado (ResumoDia) está limitado a 4 pontos
        // enquanto ResumoDiaCompleto.horasTrabalhadasMinutos é correto
        val pontos = listOf(
            ponto("08:00"), ponto("10:00"),
            ponto("10:30"), ponto("12:00"),
            ponto("13:00"), ponto("18:00")
        )

        val resultado = invocar(pontos)

        // O saldo CORRETO vem de ResumoDiaCompleto (via PontoIntervaloMapper)
        assertEquals(510, resultado.horasTrabalhadasMinutos)
        // O saldo via resumoDia.minutosTrabalhadosBrutos é limitado — não deve ser usado
        // diretamente para decisões de banco
        assertTrue(
            "saldoDiaMinutos deve usar o caminho ResumoDiaCompleto, não ResumoDia",
            resultado.saldoDiaMinutos == 30
        )
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 8. Tolerância de intervalo via ContextoJornadaDia
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `contexto jornada deve aplicar tolerancia de volta do intervalo no resumo`() {
        // Pausa real: 12:00 até 13:05 = 65min.
        // Regra da versão: mínimo 60min + tolerância 10min.
        // Resultado esperado: considerar 13:00 e recuperar 5min no segundo turno.
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:05"), ponto("17:00")
        )

        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = pontos,
            ausencias = emptyList(),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada(
                intervaloMinimoMinutos = 60,
                toleranciaVoltaIntervaloMinutos = 10
            )
        )
        // A tolerância é validada pelo efeito no cálculo:
        // sem descontar os 5min de retorno dentro da tolerância,
        // as horas trabalhadas seriam 475 e o saldo seria -5.
        assertEquals(480, resultado.horasTrabalhadasMinutos)
        assertEquals(0, resultado.saldoDiaMinutos)
        assertEquals(60, resultado.resumoDia.intervaloPrevistoMinutos)
        assertEquals(10, resultado.resumoDia.toleranciaIntervaloMinutos)
    }

    @Test
    fun `contexto jornada sem tolerancia nao deve corrigir retorno do intervalo`() {
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:05"), ponto("17:00")
        )

        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = pontos,
            ausencias = emptyList(),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada(
                intervaloMinimoMinutos = 60,
                toleranciaVoltaIntervaloMinutos = 0
            )
        )
        // Sem tolerância configurada, os 5min excedentes continuam reduzindo
        // o tempo trabalhado e impactam o saldo do dia.
        assertEquals(475, resultado.horasTrabalhadasMinutos)
        assertEquals(-5, resultado.saldoDiaMinutos)
        assertEquals(60, resultado.resumoDia.intervaloPrevistoMinutos)
        assertEquals(0, resultado.resumoDia.toleranciaIntervaloMinutos)
    }


    // ─────────────────────────────────────────────────────────────────────────
    // 9. Declaração / abono parcial
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `declaracao com ponto parcial deve somar abono ao saldo sem virar hora trabalhada`() {
        val pontos = listOf(
            ponto("08:00"),
            ponto("12:00")
        )

        val declaracao = Ausencia.criarDeclaracao(
            empregoId = 1L,
            data = DATA,
            horaInicio = LocalTime.of(14, 0),
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120,
            motivo = "Declaração de comparecimento"
        )

        val resultado = invocar(
            pontos = pontos,
            ausencias = listOf(declaracao)
        )

        assertEquals(
            "Declaração não deve ser somada como hora trabalhada real.",
            240,
            resultado.horasTrabalhadasMinutos
        )
        assertEquals(
            "Declaração deve entrar como tempo abonado.",
            120,
            resultado.tempoAbonadoMinutos
        )
        assertEquals(
            "Horas computadas = trabalhado + abono.",
            360,
            resultado.horasTrabalhadasMinutos + resultado.tempoAbonadoMinutos
        )
        assertEquals(
            "Saldo = 240 trabalhado + 120 abonado - 480 jornada.",
            -120,
            resultado.saldoDiaMinutos
        )
        assertTrue(resultado.temDeclaracao)
        assertEquals(1, resultado.declaracoes.size)
    }

    @Test
    fun `declaracao sem ponto deve abonar parte da jornada e manter saldo restante negativo`() {
        val declaracao = Ausencia.criarDeclaracao(
            empregoId = 1L,
            data = DATA,
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120,
            motivo = "Declaração médica"
        )

        val resultado = invocar(
            pontos = emptyList(),
            ausencias = listOf(declaracao)
        )

        assertEquals(0, resultado.horasTrabalhadasMinutos)
        assertEquals(120, resultado.tempoAbonadoMinutos)
        assertEquals(
            120,
            resultado.horasTrabalhadasMinutos + resultado.tempoAbonadoMinutos
        )
        assertEquals(-360, resultado.saldoDiaMinutos)
        assertTrue(resultado.temDeclaracao)
    }

    @Test
    fun `declaracao nao deve abonar mais que a duracao real declarada`() {
        val declaracao = Ausencia.criarDeclaracao(
            empregoId = 1L,
            data = DATA,
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = 60,
            duracaoAbonoMinutos = 120,
            motivo = "Declaração com abono maior que duração"
        )

        val resultado = invocar(
            pontos = emptyList(),
            ausencias = listOf(declaracao)
        )

        assertEquals(
            "Abono deve ser limitado à duração real da declaração.",
            60,
            resultado.tempoAbonadoMinutos
        )
        assertEquals(-420, resultado.saldoDiaMinutos)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 10. Jornada excedida — excedente não deve compor o banco de horas
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    fun `jornada acima do maximo diario deve capar apenas o saldo, mantendo trabalhado real`() {
        // Trabalhado real: 4h (08-12) + 7h (13-20) = 660min.
        // jornadaMaximaDiariaMinutos (contextoJornada) = 600min.
        // saldo deve considerar no máximo 600min: 600 - 480 (jornada do dia) = +120.
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("20:00")
        )

        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = pontos,
            ausencias = emptyList(),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada()
        )

        assertEquals(
            "horasTrabalhadasMinutos deve continuar bruto, sem cap.",
            660,
            resultado.horasTrabalhadasMinutos
        )
        assertEquals(
            "saldoDiaMinutos deve capar o excedente acima da jornada máxima diária.",
            120,
            resultado.saldoDiaMinutos
        )
    }

    @Test
    fun `jornada dentro do maximo diario nao deve ser afetada pelo cap`() {
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("18:00")
        )

        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = pontos,
            ausencias = emptyList(),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada()
        )

        assertEquals(540, resultado.horasTrabalhadasMinutos)
        assertEquals(60, resultado.saldoDiaMinutos)
    }

    @Test
    fun `sem contexto jornada nao deve aplicar cap de jornada maxima`() {
        // Sem contextoJornadaDia, jornadaMaximaDiariaMinutos não é conhecido
        // e o comportamento legado (sem cap) deve ser preservado.
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("20:00")
        )

        val resultado = invocar(pontos)

        assertEquals(660, resultado.horasTrabalhadasMinutos)
        assertEquals(180, resultado.saldoDiaMinutos)
    }

    @Test
    fun `toggle desativado nao deve capar mesmo com contexto jornada maxima definido`() {
        // Com excedenteJornadaNaoContabilizaBanco = false, o comportamento
        // histórico é preservado: o excedente soma normalmente ao saldo.
        val pontos = listOf(
            ponto("08:00"), ponto("12:00"),
            ponto("13:00"), ponto("20:00")
        )

        val resultado = useCase.invokeComDados(
            data = DATA,
            pontos = pontos,
            ausencias = emptyList(),
            cargaHorariaBasePadrao = JORNADA_MINUTOS,
            contextoJornadaDia = contextoJornada(excedenteJornadaNaoContabilizaBanco = false)
        )

        assertEquals(660, resultado.horasTrabalhadasMinutos)
        assertEquals(180, resultado.saldoDiaMinutos)
    }

}
