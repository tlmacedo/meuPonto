// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/MontarDiasHistoricoUseCaseTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.JustificativaDia
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste

/**
 * Caracteriza `MontarDiasHistoricoUseCase.invoke`, extraído sem alteração de lógica do
 * antigo `HistoryViewModel.processarDadosPeriodos`.
 *
 * Como `configuracaoEmprego = null` e não há versão de jornada cadastrada
 * (`versaoJornadaRepository.buscarPorEmprego` retorna vazio), o caminho do
 * `resumoCompleto` dentro do use case cai no branch `else` de
 * `obterResumoDiaCompletoUseCase.invokeComDados(...)`. Como essa dependência é
 * mockada, o teste estuba `invokeComDados` para devolver um [ResumoDiaCompleto]
 * real, construído a partir dos mesmos feriados/ausências que o use case
 * calculou e repassou como argumento — evitando que as asserções fiquem
 * trivialmente verdadeiras/falsas independente do que foi passado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MontarDiasHistoricoUseCaseTest {

    private val testDispatcher = StandardTestDispatcher()
    private val versaoJornadaRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository>(relaxed = true)
    private val horarioDiaSemanaRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository>(relaxed = true)
    private val obterResumoDiaCompletoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase>(relaxed = true)
    private val validarIntegridadeDiaUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase>(relaxed = true)

    private val pontoRepository = mockk<PontoRepository>(relaxed = true)
    private val justificativaDiaRepository = mockk<JustificativaDiaRepository>(relaxed = true)

    private lateinit var useCase: MontarDiasHistoricoUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { versaoJornadaRepository.buscarPorEmprego(any()) } returns emptyList()
        useCase = MontarDiasHistoricoUseCase(
            versaoJornadaRepository,
            horarioDiaSemanaRepository,
            obterResumoDiaCompletoUseCase,
            validarIntegridadeDiaUseCase,
            pontoRepository,
            justificativaDiaRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `dia com feriado ativo aparece marcado no resultado`() = runTest {
        val emprego = mockk<br.com.tlmacedo.meuponto.domain.model.Emprego>(relaxed = true) {
            every { id } returns 1L
        }
        val dia = LocalDate.of(2026, 11, 15)
        val feriado = mockk<br.com.tlmacedo.meuponto.domain.model.feriado.Feriado>(relaxed = true) {
            every { ativo } returns true
            every { getDataParaAno(2026) } returns dia
        }

        // Estuba o branch "sem contexto de jornada" (invokeComDados) para devolver
        // um ResumoDiaCompleto real com o feriado recebido, exatamente como a
        // implementação real de ObterResumoDiaCompletoUseCase faria.
        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(),
                pontos = any(),
                ausencias = any(),
                feriados = any(),
                horarioDia = any(),
                cargaHorariaBasePadrao = any(),
                acrescimoPontes = any(),
                toleranciaIntervaloGlobal = any()
            )
        } answers {
            val dataChamada = firstArg<LocalDate>()
            @Suppress("UNCHECKED_CAST")
            val feriadosChamada =
                invocation.args[4] as List<br.com.tlmacedo.meuponto.domain.model.feriado.Feriado>
            ResumoDiaCompleto(
                data = dataChamada,
                resumoDia = ResumoDia(data = dataChamada),
                feriadosDoDia = feriadosChamada
            )
        }

        val resultado = useCase(
            empregoId = 1L,
            emprego = emprego,
            configuracaoEmprego = null,
            dataInicio = dia,
            dataFim = dia,
            periodosSelecionados = listOf(PeriodoHistorico(dia, dia)),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = listOf(feriado),
            ajustes = emptyList(),
            saldoInicialPeriodo = 0
        )

        assertEquals(1, resultado.diasHistorico.size)
        assertTrue(resultado.diasHistorico.first().temFeriado)
    }

    @Test
    fun `dia com ausencia ativa aparece na lista de ausencias do resultado`() = runTest {
        val emprego = mockk<br.com.tlmacedo.meuponto.domain.model.Emprego>(relaxed = true) {
            every { id } returns 1L
        }
        val dia = LocalDate.of(2026, 11, 15)
        val ausencia = mockk<br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia>(relaxed = true) {
            every { ativo } returns true
            every { dataInicio } returns dia
            every { dataFim } returns dia
        }

        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(),
                pontos = any(),
                ausencias = any(),
                feriados = any(),
                horarioDia = any(),
                cargaHorariaBasePadrao = any(),
                acrescimoPontes = any(),
                toleranciaIntervaloGlobal = any()
            )
        } answers {
            val dataChamada = firstArg<LocalDate>()
            @Suppress("UNCHECKED_CAST")
            val ausenciasChamada =
                invocation.args[2] as List<br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia>
            ResumoDiaCompleto(
                data = dataChamada,
                resumoDia = ResumoDia(data = dataChamada),
                ausencias = ausenciasChamada
            )
        }

        val resultado = useCase(
            empregoId = 1L,
            emprego = emprego,
            configuracaoEmprego = null,
            dataInicio = dia,
            dataFim = dia,
            periodosSelecionados = listOf(PeriodoHistorico(dia, dia)),
            pontos = emptyList(),
            ausencias = listOf(ausencia),
            feriados = emptyList(),
            ajustes = emptyList(),
            saldoInicialPeriodo = 0
        )

        assertEquals(1, resultado.todasAusencias.size)
        assertTrue(resultado.diasHistorico.first().ausencias.isNotEmpty())
    }

    // ---------------------------------------------------------------------
    // Caracterização do acúmulo de saldo (rede de proteção para a troca do eixo
    // de carga: o laço diário parte de saldoInicialCalendario, não do período RH).
    // ---------------------------------------------------------------------

    private fun empregoFake() =
        mockk<br.com.tlmacedo.meuponto.domain.model.Emprego>(relaxed = true) {
            every { id } returns 1L
        }

    /** Ponto mínimo, só para marcar que o dia tem registro (dia sem ponto e sem ausência tem saldo 0). */
    private fun pontoDoDia(data: LocalDate) =
        br.com.tlmacedo.meuponto.domain.model.Ponto(
            empregoId = 1L,
            dataHora = data.atTime(8, 0),
            horaConsiderada = java.time.LocalTime.of(8, 0)
        )

    /**
     * Estuba o branch sem jornada para devolver um resumo com o saldo definido por data.
     * Datas do mapa recebem um ponto (dia com registro); as demais ficam sem ponto e sem
     * ausência e trazem [saldoCalculadoDiaVazio], que o resumo deve ignorar (saldo 0).
     */
    private fun estubarSaldoPorData(
        saldos: Map<LocalDate, Int>,
        saldoCalculadoDiaVazio: Int = 0
    ) {
        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(),
                pontos = any(),
                ausencias = any(),
                feriados = any(),
                horarioDia = any(),
                cargaHorariaBasePadrao = any(),
                acrescimoPontes = any(),
                toleranciaIntervaloGlobal = any()
            )
        } answers {
            val dataChamada = firstArg<LocalDate>()
            ResumoDiaCompleto(
                data = dataChamada,
                resumoDia = ResumoDia(data = dataChamada),
                pontos = if (dataChamada in saldos) listOf(pontoDoDia(dataChamada)) else emptyList(),
                ausencias = secondArg<List<Ausencia>>(),
                saldoDiaMinutosCalculado = saldos[dataChamada] ?: saldoCalculadoDiaVazio
            )
        }
    }

    @Test
    fun saldoAcumuladoPorDiaIgnoraPeriodoRhEUsaSaldoInicialDoCalendario() = runTest {
        val d1 = LocalDate.of(2026, 3, 2)
        val d2 = LocalDate.of(2026, 3, 3)
        estubarSaldoPorData(mapOf(d1 to 30, d2 to -10))

        val resultado = useCase(
            empregoId = 1L,
            emprego = empregoFake(),
            configuracaoEmprego = null,
            dataInicio = d1,
            dataFim = d2,
            // Período RH começa só em d2: não pode afetar a base do laço diário.
            periodosSelecionados = listOf(PeriodoHistorico(d2, d2)),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = emptyList(),
            ajustes = emptyList(),
            saldoInicialPeriodo = 999,
            saldoInicialCalendario = 120
        )

        assertEquals(mapOf(d1 to 150, d2 to 140), resultado.saldosAcumulados)
    }

    @Test
    fun saldoInicialCalendarioPadraoEhOSaldoInicialDoPeriodo() = runTest {
        val d1 = LocalDate.of(2026, 3, 2)
        val d2 = LocalDate.of(2026, 3, 3)
        estubarSaldoPorData(mapOf(d1 to 30, d2 to -10))

        val resultado = useCase(
            empregoId = 1L,
            emprego = empregoFake(),
            configuracaoEmprego = null,
            dataInicio = d1,
            dataFim = d2,
            periodosSelecionados = listOf(PeriodoHistorico(d1, d2)),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = emptyList(),
            ajustes = emptyList(),
            saldoInicialPeriodo = 100
        )

        assertEquals(mapOf(d1 to 130, d2 to 120), resultado.saldosAcumulados)
    }

    @Test
    fun ajusteDeSaldoEntraNoAcumuladoDoDiaDoAjuste() = runTest {
        val d1 = LocalDate.of(2026, 3, 2)
        val d2 = LocalDate.of(2026, 3, 3)
        estubarSaldoPorData(mapOf(d1 to 30, d2 to -10))
        val ajuste = br.com.tlmacedo.meuponto.domain.model.AjusteSaldo(
            empregoId = 1L,
            data = d2,
            minutos = 15,
            justificativa = "Ajuste de teste"
        )

        val resultado = useCase(
            empregoId = 1L,
            emprego = empregoFake(),
            configuracaoEmprego = null,
            dataInicio = d1,
            dataFim = d2,
            periodosSelecionados = listOf(PeriodoHistorico(d1, d2)),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = emptyList(),
            ajustes = listOf(ajuste),
            saldoInicialPeriodo = 0,
            saldoInicialCalendario = 120
        )

        // d1: 120 + 30 = 150; d2: 150 - 10 + 15 = 155
        assertEquals(mapOf(d1 to 150, d2 to 155), resultado.saldosAcumulados)
    }

    @Test
    fun diaFuturoNaoAcumulaSaldoEMantemOSaldoInicialDoCalendario() = runTest {
        val f1 = LocalDate.now().plusDays(5)
        val f2 = LocalDate.now().plusDays(6)
        estubarSaldoPorData(mapOf(f1 to 30, f2 to 30))

        val resultado = useCase(
            empregoId = 1L,
            emprego = empregoFake(),
            configuracaoEmprego = null,
            dataInicio = f1,
            dataFim = f2,
            periodosSelecionados = listOf(PeriodoHistorico(f1, f2)),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = emptyList(),
            ajustes = emptyList(),
            saldoInicialPeriodo = 0,
            saldoInicialCalendario = 120
        )

        assertEquals(mapOf(f1 to 120, f2 to 120), resultado.saldosAcumulados)
    }

    @Test
    fun `dias sem registro nao alteram o saldo acumulado`() = runTest {
        // Sete dias corridos passados (seg a dom); só d1 e d4 têm ponto.
        val dias = (0L..6L).map { LocalDate.of(2026, 3, 2).plusDays(it) }
        val d1 = dias[0]
        val d4 = dias[3]
        // Os cinco dias vazios chegam com -480 do cálculo de saldo por data; o resumo
        // deve ignorá-los e o acumulado não pode ter nenhum débito de jornada.
        estubarSaldoPorData(mapOf(d1 to 30, d4 to -10), saldoCalculadoDiaVazio = -480)

        val resultado = useCase(
            empregoId = 1L,
            emprego = empregoFake(),
            configuracaoEmprego = null,
            dataInicio = dias.first(),
            dataFim = dias.last(),
            periodosSelecionados = listOf(PeriodoHistorico(dias.first(), dias.last())),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = emptyList(),
            ajustes = emptyList(),
            saldoInicialPeriodo = 100
        )

        // 100 + 30 - 10 = 120; dias vazios mantêm o saldo do dia anterior.
        assertEquals(120, resultado.saldosAcumulados[dias.last()])
        assertEquals(
            mapOf(
                dias[0] to 130, dias[1] to 130, dias[2] to 130, dias[3] to 120,
                dias[4] to 120, dias[5] to 120, dias[6] to 120
            ),
            resultado.saldosAcumulados
        )
    }

    @Test
    fun `falta injustificada reduz o acumulado e dias vazios mantem o saldo`() = runTest {
        val dias = (0L..3L).map { LocalDate.of(2026, 3, 2).plusDays(it) }
        val falta = Ausencia(
            empregoId = 1L,
            tipo = TipoAusencia.Falta.Injustificada,
            dataInicio = dias[1],
            dataFim = dias[1]
        )
        estubarSaldoPorData(mapOf(dias[0] to 30, dias[1] to -480), saldoCalculadoDiaVazio = -480)

        val resultado = useCase(
            empregoId = 1L,
            emprego = empregoFake(),
            configuracaoEmprego = null,
            dataInicio = dias.first(),
            dataFim = dias.last(),
            periodosSelecionados = listOf(PeriodoHistorico(dias.first(), dias.last())),
            pontos = emptyList(),
            ausencias = listOf(falta),
            feriados = emptyList(),
            ajustes = emptyList(),
            saldoInicialPeriodo = 100
        )

        // 100 + 30 = 130; a falta debita 480 (-350); os dias vazios seguintes não mudam nada.
        assertEquals(
            mapOf(dias[0] to 130, dias[1] to -350, dias[2] to -350, dias[3] to -350),
            resultado.saldosAcumulados
        )
    }

    // ---------------------------------------------------------------------
    // Marcador de pendência para dia útil sem registro (contexto 1ª batida + justificativa).
    // Usa o validador real: o caminho com `resumo` não toca nos repositórios dele.
    // ---------------------------------------------------------------------

    private fun useCaseComValidadorReal() = MontarDiasHistoricoUseCase(
        versaoJornadaRepository,
        horarioDiaSemanaRepository,
        obterResumoDiaCompletoUseCase,
        ValidarIntegridadeDiaUseCase(
            obterResumoDiaCompletoUseCase,
            mockk(relaxed = true),
            mockk(relaxed = true),
            mockk(relaxed = true),
            mockk(relaxed = true),
            resolvedorDeTeste()
        ),
        pontoRepository,
        justificativaDiaRepository
    )

    /** Dias vazios chegam como dia útil (carga prevista) para o validador. */
    private fun estubarDiasUteisSemPonto() {
        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(), pontos = any(), ausencias = any(), feriados = any(),
                horarioDia = any(), cargaHorariaBasePadrao = any(), acrescimoPontes = any(),
                toleranciaIntervaloGlobal = any()
            )
        } answers {
            val d = firstArg<LocalDate>()
            ResumoDiaCompleto(
                data = d,
                resumoDia = ResumoDia(data = d),
                horarioDiaSemana = HorarioDiaSemana(
                    empregoId = 1L,
                    diaSemana = DiaSemana.fromJavaDayOfWeek(d.dayOfWeek)
                ),
                saldoDiaMinutosCalculado = -480
            )
        }
    }

    private suspend fun montarSemRegistro(
        inicio: LocalDate,
        fim: LocalDate,
        uc: MontarDiasHistoricoUseCase = useCaseComValidadorReal()
    ) = uc(
        empregoId = 1L,
        emprego = empregoFake(),
        configuracaoEmprego = null,
        dataInicio = inicio,
        dataFim = fim,
        periodosSelecionados = listOf(PeriodoHistorico(inicio, fim)),
        pontos = emptyList(),
        ausencias = emptyList(),
        feriados = emptyList(),
        ajustes = emptyList(),
        saldoInicialPeriodo = 100
    )

    @Test
    fun `dia util passado sem registro depois da primeira batida marca pendencia sem mexer no saldo`() = runTest {
        val d1 = LocalDate.of(2026, 3, 2)
        val d2 = LocalDate.of(2026, 3, 3)
        estubarDiasUteisSemPonto()
        coEvery { pontoRepository.buscarPrimeiraData(1L) } returns d1.minusDays(10)
        coEvery { justificativaDiaRepository.listarPorPeriodo(1L, d1, d2) } returns emptyList()

        val resultado = montarSemRegistro(d1, d2)

        resultado.diasHistorico.forEach {
            assertNotNull(it.pendenciaDia)
            assertTrue(it.temMarcaDePendencia())
            assertEquals(0, it.resumoCompleto.saldoDiaMinutos)
        }
        assertEquals(mapOf(d1 to 100, d2 to 100), resultado.saldosAcumulados)
        coVerify(exactly = 1) { pontoRepository.buscarPrimeiraData(1L) }
        coVerify(exactly = 1) { justificativaDiaRepository.listarPorPeriodo(1L, d1, d2) }
    }

    @Test
    fun `dia justificado vira informativo e nao acende a marca`() = runTest {
        val d1 = LocalDate.of(2026, 3, 2)
        val d2 = LocalDate.of(2026, 3, 3)
        estubarDiasUteisSemPonto()
        coEvery { pontoRepository.buscarPrimeiraData(1L) } returns d1.minusDays(10)
        coEvery { justificativaDiaRepository.listarPorPeriodo(1L, d1, d2) } returns listOf(
            JustificativaDia(1L, d1, "Consulta", d1.atTime(9, 0))
        )

        val resultado = montarSemRegistro(d1, d2)
        val porData = resultado.diasHistorico.associateBy { it.data }

        val justificado = porData.getValue(d1)
        assertEquals(
            br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto.INFO,
            justificado.pendenciaDia?.status
        )
        assertFalse(justificado.temMarcaDePendencia())
        assertTrue(porData.getValue(d2).temMarcaDePendencia())
        assertEquals(0, justificado.resumoCompleto.saldoDiaMinutos)
    }

    @Test
    fun `dia antes da primeira batida ou sem batida alguma nao marca`() = runTest {
        val d1 = LocalDate.of(2026, 3, 2)
        estubarDiasUteisSemPonto()

        // Sem nenhuma batida no emprego.
        coEvery { pontoRepository.buscarPrimeiraData(1L) } returns null
        assertNull(montarSemRegistro(d1, d1).diasHistorico.single().pendenciaDia)

        // Dia anterior à primeira batida.
        coEvery { pontoRepository.buscarPrimeiraData(1L) } returns d1.plusDays(5)
        val antes = montarSemRegistro(d1, d1).diasHistorico.single()
        assertNull(antes.pendenciaDia)
        assertFalse(antes.temMarcaDePendencia())
    }
}
