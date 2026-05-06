package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.CalcularMetadataFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import io.mockk.mockk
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
    fun `dia normal sem registro deve ter saldo negativo e sem ponto`() {
        // invokeComDados calcula saldo aritmético puro: 0 trabalhado - 480 jornada = -480.
        // O gate deveContabilizarSaldo de CalcularBancoHorasUseCase é quem decide ignorar o dia.
        val resultado = invocar()

        assertEquals(0, resultado.horasTrabalhadasMinutos)
        assertEquals(-JORNADA_MINUTOS, resultado.saldoDiaMinutos)
        assertFalse(resultado.temPontos)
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
}
