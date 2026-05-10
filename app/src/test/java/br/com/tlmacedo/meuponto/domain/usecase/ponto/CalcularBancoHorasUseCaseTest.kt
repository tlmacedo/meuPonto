package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * Testes de regressão para CalcularBancoHorasUseCase.
 *
 * Foco da Fase 1.2:
 * ausência de compensação/diminuir banco deve impactar o banco de horas
 * mesmo quando o dia não possui registros de ponto.
 */
class CalcularBancoHorasUseCaseTest {

    private lateinit var pontoRepository: PontoRepository
    private lateinit var fechamentoPeriodoRepository: FechamentoPeriodoRepository
    private lateinit var ajusteSaldoRepository: AjusteSaldoRepository
    private lateinit var ausenciaRepository: AusenciaRepository
    private lateinit var feriadoRepository: FeriadoRepository
    private lateinit var versaoJornadaRepository: VersaoJornadaRepository
    private lateinit var empregoRepository: EmpregoRepository
    private lateinit var configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository
    private lateinit var horarioDiaSemanaRepository: HorarioDiaSemanaRepository
    private lateinit var obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase

    private lateinit var useCase: CalcularBancoHorasUseCase

    private val empregoId = 1L
    private val data = LocalDate.of(2026, 5, 5)
    private val jornadaMinutos = 480

    @Before
    fun setup() {
        pontoRepository = mockk(relaxed = true)
        fechamentoPeriodoRepository = mockk(relaxed = true)
        ajusteSaldoRepository = mockk(relaxed = true)
        ausenciaRepository = mockk(relaxed = true)
        feriadoRepository = mockk(relaxed = true)
        versaoJornadaRepository = mockk(relaxed = true)
        empregoRepository = mockk(relaxed = true)
        configuracaoEmpregoRepository = mockk(relaxed = true)
        horarioDiaSemanaRepository = mockk(relaxed = true)
        obterResumoDiaCompletoUseCase = mockk()

        useCase = CalcularBancoHorasUseCase(
            pontoRepository = pontoRepository,
            fechamentoPeriodoRepository = fechamentoPeriodoRepository,
            ajusteSaldoRepository = ajusteSaldoRepository,
            ausenciaRepository = ausenciaRepository,
            feriadoRepository = feriadoRepository,
            versaoJornadaRepository = versaoJornadaRepository,
            empregoRepository = empregoRepository,
            configuracaoEmpregoRepository = configuracaoEmpregoRepository,
            horarioDiaSemanaRepository = horarioDiaSemanaRepository,
            obterResumoDiaCompletoUseCase = obterResumoDiaCompletoUseCase
        )
    }

    @Test
    fun `compensacao banco sem ponto deve debitar jornada no banco de horas`() = runTest {
        val ausencia = Ausencia(
            empregoId = empregoId,
            tipo = TipoAusencia.CompensacaoBanco,
            dataInicio = data,
            dataFim = data
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.CompensacaoBanco
            ),
            pontos = emptyList(),
            ausencias = listOf(ausencia),
            tipoAusencia = TipoAusencia.CompensacaoBanco,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = -jornadaMinutos
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns listOf(ausencia)

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns emptyList()

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Compensação sem ponto deve gerar débito integral no banco.",
            -jornadaMinutos.toLong(),
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(0L, resultado.trabalhadoTotal.toMinutes())
        assertEquals(jornadaMinutos.toLong(), resultado.esperadoTotal.toMinutes())
        assertEquals(1, resultado.diasComAusencia)
        assertEquals(0, resultado.diasUteisSemRegistro)
        assertEquals(0, resultado.totalAbonosMinutos)
    }

    @Test
    fun `dia util sem ponto e sem ausencia nao deve entrar no banco como debito automatico`() = runTest {
        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = null
            ),
            pontos = emptyList(),
            ausencias = emptyList(),
            tipoAusencia = null,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = -jornadaMinutos
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns emptyList()

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Dia útil sem ponto e sem ausência deve ser pendência, não débito automático no banco.",
            0L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(0L, resultado.trabalhadoTotal.toMinutes())
        assertEquals(0L, resultado.esperadoTotal.toMinutes())
        assertEquals(0, resultado.diasComAusencia)
        assertEquals(1, resultado.diasUteisSemRegistro)
    }

    @Test
    fun `declaracao sem ponto deve entrar no banco com abono parcial e saldo restante`() = runTest {
        val declaracao = Ausencia.criarDeclaracao(
            empregoId = empregoId,
            data = data,
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120,
            motivo = "Declaração médica"
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = null
            ),
            pontos = emptyList(),
            ausencias = listOf(declaracao),
            tipoAusencia = null,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 120,
            saldoDiaMinutosCalculado = -360
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns listOf(declaracao)

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns emptyList()

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Declaração sem ponto deve impactar o banco pelo saldo restante.",
            -360L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(
            "Abono não é hora trabalhada real.",
            0L,
            resultado.trabalhadoTotal.toMinutes()
        )
        assertEquals(jornadaMinutos.toLong(), resultado.esperadoTotal.toMinutes())
        assertEquals(120, resultado.totalAbonosMinutos)
        assertEquals(1, resultado.diasComAusencia)
        assertEquals(0, resultado.diasUteisSemRegistro)
    }

    @Test
    fun `declaracao com ponto parcial deve entrar no banco sem somar abono como trabalhado`() = runTest {
        val declaracao = Ausencia.criarDeclaracao(
            empregoId = empregoId,
            data = data,
            horaInicio = LocalTime.of(14, 0),
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120,
            motivo = "Declaração de comparecimento"
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = null
            ),
            pontos = listOf(
                Ponto(
                    empregoId = empregoId,
                    dataHora = data.atTime(8, 0),
                    horaConsiderada = LocalTime.of(8, 0)
                ),
                Ponto(
                    empregoId = empregoId,
                    dataHora = data.atTime(12, 0),
                    horaConsiderada = LocalTime.of(12, 0)
                )
            ),
            ausencias = listOf(declaracao),
            tipoAusencia = null,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 120,
            saldoDiaMinutosCalculado = -120
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns listOf(declaracao)

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns emptyList()

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(-120L, resultado.saldoTotal.toMinutes())
        assertEquals(
            "Banco deve guardar apenas hora trabalhada real em trabalhadoTotal.",
            240L,
            resultado.trabalhadoTotal.toMinutes()
        )
        assertEquals(jornadaMinutos.toLong(), resultado.esperadoTotal.toMinutes())
        assertEquals(120, resultado.totalAbonosMinutos)
        assertEquals(1, resultado.diasComAusencia)
    }

    /**
     * Regressão: banco acumulado não deve ser zerado ao cruzar diaInicioFechamentoRH
     * quando o cálculo é feito via calcularParaPeriodo (ciclo da Home).
     *
     * Cenário real: ciclo iniciado em 10/02, zerarSaldoPeriodoRH=true, diaInicioFechamentoRH=11.
     * Dia 10/03 = +90 min; dia 11/03 = -216 min.
     * Esperado até 11/03: 90 - 216 = -126 min.
     * Antes da correção: na iteração do dia 11/03, o saldo era zerado antes de acumular,
     * resultando em -216 min (apenas o saldo do dia 11).
     */
    @Test
    fun `calcularParaPeriodo nao deve zerar saldo ao cruzar diaInicioFechamentoRH`() = runTest {
        val dia10 = LocalDate.of(2026, 3, 10)
        val dia11 = LocalDate.of(2026, 3, 11)

        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = LocalDate.of(2026, 2, 10),
            bancoHorasHabilitado = true,
            periodoBancoMeses = 6,
            dataInicioCicloBancoAtual = LocalDate.of(2026, 2, 10),
            zerarSaldoPeriodoRH = true,
            diaInicioFechamentoRH = 11
        )

        val emprego = Emprego(id = empregoId, nome = "Teste")

        val horario = HorarioDiaSemana(
            id = 1L,
            empregoId = empregoId,
            versaoJornadaId = 1L,
            diaSemana = DiaSemana.TERCA,
            ativo = true,
            cargaHorariaMinutos = jornadaMinutos
        )

        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versao
        coEvery { versaoJornadaRepository.buscarPorEmprego(empregoId) } returns listOf(versao)
        coEvery { empregoRepository.buscarPorId(empregoId) } returns emprego
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns mockk(relaxed = true)
        coEvery { horarioDiaSemanaRepository.buscarPorVersaoJornada(1L) } returns listOf(
            horario,
            horario.copy(diaSemana = DiaSemana.QUARTA)
        )
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(empregoId, dia10, dia11) } returns emptyList()
        coEvery { ausenciaRepository.buscarPorPeriodo(empregoId, dia10, dia11) } returns emptyList()
        coEvery { feriadoRepository.buscarPorPeriodo(dia10, dia11) } returns emptyList()

        val resumoDia10 = resumoSimples(dia10, saldoMinutos = 90)
        val resumoDia11 = resumoSimples(dia11, saldoMinutos = -216)

        coEvery {
            obterResumoDiaCompletoUseCase.invokeComPrecarregados(
                data = dia10,
                pontos = emptyList(),
                ausencias = emptyList(),
                feriados = emptyList(),
                contextoJornadaDia = any()
            )
        } returns resumoDia10

        coEvery {
            obterResumoDiaCompletoUseCase.invokeComPrecarregados(
                data = dia11,
                pontos = emptyList(),
                ausencias = emptyList(),
                feriados = emptyList(),
                contextoJornadaDia = any()
            )
        } returns resumoDia11

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = dia10,
            dataFim = dia11
        )

        assertEquals(
            "Banco deve acumular sem zerar ao cruzar o diaInicioFechamentoRH dentro do ciclo.",
            (90L - 216L),
            resultado.saldoTotal.toMinutes()
        )
    }


    @Test
    fun `feriado sem ponto nao deve alterar banco nem virar dia util sem registro`() = runTest {
        val feriado = Feriado.criarNacional(
            nome = "Feriado teste",
            dia = data.dayOfMonth,
            mes = data.monthValue
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = 0,
                intervaloPrevistoMinutos = 0,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.Feriado.Oficial
            ),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriadosDoDia = listOf(feriado),
            tipoAusencia = TipoAusencia.Feriado.Oficial,
            jornadaConsideradaMinutosCalculada = 0,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 0
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns listOf(feriado)

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Feriado sem ponto deve manter banco inalterado.",
            0L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(0L, resultado.trabalhadoTotal.toMinutes())
        assertEquals(0L, resultado.esperadoTotal.toMinutes())
        assertEquals(0, resultado.diasComAusencia)
        assertEquals(
            "Feriado sem ponto não deve ser tratado como dia útil sem registro.",
            0,
            resultado.diasUteisSemRegistro
        )
    }

    @Test
    fun `feriado com ponto deve somar horas trabalhadas como saldo positivo`() = runTest {
        val feriado = Feriado.criarNacional(
            nome = "Feriado trabalhado",
            dia = data.dayOfMonth,
            mes = data.monthValue
        )

        val pontos = listOf(
            Ponto(
                empregoId = empregoId,
                dataHora = data.atTime(8, 0),
                horaConsiderada = LocalTime.of(8, 0)
            ),
            Ponto(
                empregoId = empregoId,
                dataHora = data.atTime(12, 0),
                horaConsiderada = LocalTime.of(12, 0)
            )
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                entrada = LocalTime.of(8, 0),
                saida = LocalTime.of(12, 0),
                jornadaPrevistaMinutos = 0,
                intervaloPrevistoMinutos = 0,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.Feriado.Oficial
            ),
            pontos = pontos,
            ausencias = emptyList(),
            feriadosDoDia = listOf(feriado),
            tipoAusencia = TipoAusencia.Feriado.Oficial,
            jornadaConsideradaMinutosCalculada = 0,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 240
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns listOf(feriado)

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Trabalho em feriado deve entrar como saldo positivo.",
            240L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(240L, resultado.trabalhadoTotal.toMinutes())
        assertEquals(0L, resultado.esperadoTotal.toMinutes())
        assertEquals(0, resultado.diasUteisSemRegistro)
    }

    @Test
    fun `declaracao sobreposta a feriado nao deve gerar debito duplicado no banco`() = runTest {
        val feriado = Feriado.criarNacional(
            nome = "Feriado com declaração",
            dia = data.dayOfMonth,
            mes = data.monthValue
        )

        val declaracao = Ausencia.criarDeclaracao(
            empregoId = empregoId,
            data = data,
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120,
            motivo = "Declaração em dia especial"
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = 0,
                intervaloPrevistoMinutos = 0,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.Feriado.Oficial
            ),
            pontos = emptyList(),
            ausencias = listOf(declaracao),
            feriadosDoDia = listOf(feriado),
            tipoAusencia = TipoAusencia.Feriado.Oficial,
            jornadaConsideradaMinutosCalculada = 0,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 0
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns listOf(declaracao)

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns listOf(feriado)

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Declaração sobreposta a feriado não deve duplicar débito nem descontar jornada zerada.",
            0L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(0L, resultado.trabalhadoTotal.toMinutes())
        assertEquals(0L, resultado.esperadoTotal.toMinutes())
        assertEquals(1, resultado.diasComAusencia)
        assertEquals(0, resultado.diasUteisSemRegistro)
    }

    @Test
    fun `periodo com dia normal feriado e declaracao deve somar exatamente os saldos diarios`() = runTest {
        val diaNormal = LocalDate.of(2026, 5, 4)
        val diaFeriado = LocalDate.of(2026, 5, 5)
        val diaDeclaracao = LocalDate.of(2026, 5, 6)

        val feriado = Feriado.criarNacional(
            nome = "Feriado no período",
            dia = diaFeriado.dayOfMonth,
            mes = diaFeriado.monthValue
        )

        val declaracao = Ausencia.criarDeclaracao(
            empregoId = empregoId,
            data = diaDeclaracao,
            horaInicio = LocalTime.of(14, 0),
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120,
            motivo = "Declaração no período"
        )

        val pontosDiaNormal = listOf(
            Ponto(
                empregoId = empregoId,
                dataHora = diaNormal.atTime(8, 0),
                horaConsiderada = LocalTime.of(8, 0)
            ),
            Ponto(
                empregoId = empregoId,
                dataHora = diaNormal.atTime(17, 0),
                horaConsiderada = LocalTime.of(17, 0)
            )
        )

        val resumoDiaNormal = ResumoDiaCompleto(
            data = diaNormal,
            resumoDia = ResumoDia(
                data = diaNormal,
                entrada = LocalTime.of(8, 0),
                saida = LocalTime.of(17, 0),
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0
            ),
            pontos = pontosDiaNormal,
            ausencias = emptyList(),
            tipoAusencia = null,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 60
        )

        val resumoFeriado = ResumoDiaCompleto(
            data = diaFeriado,
            resumoDia = ResumoDia(
                data = diaFeriado,
                jornadaPrevistaMinutos = 0,
                intervaloPrevistoMinutos = 0,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.Feriado.Oficial
            ),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriadosDoDia = listOf(feriado),
            tipoAusencia = TipoAusencia.Feriado.Oficial,
            jornadaConsideradaMinutosCalculada = 0,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 0
        )

        val resumoDeclaracao = ResumoDiaCompleto(
            data = diaDeclaracao,
            resumoDia = ResumoDia(
                data = diaDeclaracao,
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = null
            ),
            pontos = emptyList(),
            ausencias = listOf(declaracao),
            tipoAusencia = null,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 120,
            saldoDiaMinutosCalculado = -360
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, diaNormal, diaDeclaracao)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, diaNormal, diaDeclaracao)
        } returns listOf(declaracao)

        coEvery {
            feriadoRepository.buscarPorPeriodo(diaNormal, diaDeclaracao)
        } returns listOf(feriado)

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = diaNormal)
        } returns resumoDiaNormal

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = diaFeriado)
        } returns resumoFeriado

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = diaDeclaracao)
        } returns resumoDeclaracao

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = diaNormal,
            dataFim = diaDeclaracao
        )

        assertEquals(
            "Banco deve ser a soma exata dos saldos diários: +60 + 0 - 360.",
            -300L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(
            "Abono de declaração deve ser contabilizado como abono, não como hora trabalhada real.",
            120,
            resultado.totalAbonosMinutos
        )
        assertEquals(1, resultado.diasComAusencia)
        assertEquals(0, resultado.diasUteisSemRegistro)
    }



    @Test
    fun `ferias sem ponto nao deve alterar banco nem virar dia util sem registro`() = runTest {
        val ferias = Ausencia.criarFerias(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data,
            dataInicioPeriodoAquisitivo = LocalDate.of(2025, 1, 1),
            dataFimPeriodoAquisitivo = LocalDate.of(2025, 12, 31)
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = 0,
                intervaloPrevistoMinutos = 0,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.Ferias
            ),
            pontos = emptyList(),
            ausencias = listOf(ferias),
            tipoAusencia = TipoAusencia.Ferias,
            jornadaConsideradaMinutosCalculada = 0,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 0
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns listOf(ferias)

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns emptyList()

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Férias sem ponto devem zerar a jornada e manter o banco inalterado.",
            0L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(0L, resultado.trabalhadoTotal.toMinutes())
        assertEquals(0L, resultado.esperadoTotal.toMinutes())
        assertEquals(
            "Férias sem impacto no banco não incrementam diasComAusencia neste agregador.",
            0,
            resultado.diasComAusencia
        )
        assertEquals(
            "Férias não devem aparecer como dia útil sem registro.",
            0,
            resultado.diasUteisSemRegistro
        )
    }

    @Test
    fun `ferias com ajuste manual positivo deve refletir somente o ajuste no banco`() = runTest {
        val ferias = Ausencia.criarFerias(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data,
            dataInicioPeriodoAquisitivo = LocalDate.of(2025, 1, 1),
            dataFimPeriodoAquisitivo = LocalDate.of(2025, 12, 31)
        )

        val ajuste = AjusteSaldo.criarManual(
            empregoId = empregoId,
            data = data,
            minutos = 90,
            justificativa = "Ajuste positivo durante férias"
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = 0,
                intervaloPrevistoMinutos = 0,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.Ferias
            ),
            pontos = emptyList(),
            ausencias = listOf(ferias),
            tipoAusencia = TipoAusencia.Ferias,
            jornadaConsideradaMinutosCalculada = 0,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 0
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns listOf(ajuste)

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns listOf(ferias)

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns emptyList()

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Em férias, sem ponto e jornada zerada, o banco deve refletir somente o ajuste manual.",
            90L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(90, resultado.totalAjustesMinutos)
        assertEquals(0L, resultado.trabalhadoTotal.toMinutes())
        assertEquals(0L, resultado.esperadoTotal.toMinutes())
        assertEquals(
            "O ajuste manual impacta o banco, mas férias sem saldo diário não incrementam diasComAusencia.",
            0,
            resultado.diasComAusencia
        )
        assertEquals(0, resultado.diasUteisSemRegistro)
    }

    @Test
    fun `periodo com dia normal ferias e ajuste manual deve somar saldos diarios mais ajuste`() = runTest {
        val diaNormal = LocalDate.of(2026, 5, 4)
        val diaFerias = LocalDate.of(2026, 5, 5)
        val diaFinal = LocalDate.of(2026, 5, 6)

        val ferias = Ausencia.criarFerias(
            empregoId = empregoId,
            dataInicio = diaFerias,
            dataFim = diaFinal,
            dataInicioPeriodoAquisitivo = LocalDate.of(2025, 1, 1),
            dataFimPeriodoAquisitivo = LocalDate.of(2025, 12, 31)
        )

        val ajuste = AjusteSaldo.criarManual(
            empregoId = empregoId,
            data = diaFerias,
            minutos = -45,
            justificativa = "Correção negativa no período com férias"
        )

        val pontosDiaNormal = listOf(
            Ponto(
                empregoId = empregoId,
                dataHora = diaNormal.atTime(8, 0),
                horaConsiderada = LocalTime.of(8, 0)
            ),
            Ponto(
                empregoId = empregoId,
                dataHora = diaNormal.atTime(17, 0),
                horaConsiderada = LocalTime.of(17, 0)
            )
        )

        val resumoDiaNormal = ResumoDiaCompleto(
            data = diaNormal,
            resumoDia = ResumoDia(
                data = diaNormal,
                entrada = LocalTime.of(8, 0),
                saida = LocalTime.of(17, 0),
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0
            ),
            pontos = pontosDiaNormal,
            ausencias = emptyList(),
            tipoAusencia = null,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 60
        )

        val resumoFeriasDia1 = ResumoDiaCompleto(
            data = diaFerias,
            resumoDia = ResumoDia(
                data = diaFerias,
                jornadaPrevistaMinutos = 0,
                intervaloPrevistoMinutos = 0,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.Ferias
            ),
            pontos = emptyList(),
            ausencias = listOf(ferias),
            tipoAusencia = TipoAusencia.Ferias,
            jornadaConsideradaMinutosCalculada = 0,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 0
        )

        val resumoFeriasDia2 = resumoFeriasDia1.copy(
            data = diaFinal,
            resumoDia = resumoFeriasDia1.resumoDia.copy(data = diaFinal)
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, diaNormal, diaFinal)
        } returns listOf(ajuste)

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, diaNormal, diaFinal)
        } returns listOf(ferias)

        coEvery {
            feriadoRepository.buscarPorPeriodo(diaNormal, diaFinal)
        } returns emptyList()

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = diaNormal)
        } returns resumoDiaNormal

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = diaFerias)
        } returns resumoFeriasDia1

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = diaFinal)
        } returns resumoFeriasDia2

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = diaNormal,
            dataFim = diaFinal
        )

        assertEquals(
            "Banco deve somar saldos diários e aplicar ajuste manual uma única vez: +60 + 0 + 0 - 45.",
            15L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(-45, resultado.totalAjustesMinutos)
        assertEquals(
            "Dias de férias zerados não entram como ausência contabilizada no banco quando não há saldo diário.",
            0,
            resultado.diasComAusencia
        )
        assertEquals(0, resultado.diasUteisSemRegistro)
    }

    @Test
    fun `ferias sobrepostas a feriado devem manter jornada zerada sem debito duplicado`() = runTest {
        val feriado = Feriado.criarNacional(
            nome = "Feriado durante férias",
            dia = data.dayOfMonth,
            mes = data.monthValue
        )

        val ferias = Ausencia.criarFerias(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data,
            dataInicioPeriodoAquisitivo = LocalDate.of(2025, 1, 1),
            dataFimPeriodoAquisitivo = LocalDate.of(2025, 12, 31)
        )

        val resumo = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = 0,
                intervaloPrevistoMinutos = 0,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = TipoAusencia.Ferias
            ),
            pontos = emptyList(),
            ausencias = listOf(ferias),
            feriadosDoDia = listOf(feriado),
            tipoAusencia = TipoAusencia.Ferias,
            jornadaConsideradaMinutosCalculada = 0,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = 0
        )

        coEvery {
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data)
        } returns emptyList()

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, data, data)
        } returns listOf(ferias)

        coEvery {
            feriadoRepository.buscarPorPeriodo(data, data)
        } returns listOf(feriado)

        coEvery {
            obterResumoDiaCompletoUseCase(empregoId = empregoId, data = data)
        } returns resumo

        val resultado = useCase.calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = data,
            dataFim = data
        )

        assertEquals(
            "Férias sobrepostas a feriado devem manter banco zerado, sem débito duplicado.",
            0L,
            resultado.saldoTotal.toMinutes()
        )
        assertEquals(0L, resultado.trabalhadoTotal.toMinutes())
        assertEquals(0L, resultado.esperadoTotal.toMinutes())
        assertEquals(
            "Férias sobrepostas a feriado mantêm banco zerado e não incrementam diasComAusencia no agregador.",
            0,
            resultado.diasComAusencia
        )
        assertEquals(0, resultado.diasUteisSemRegistro)
    }


    private fun resumoSimples(data: LocalDate, saldoMinutos: Int): ResumoDiaCompleto =
        ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                entrada = LocalTime.of(8, 0),
                saida = LocalTime.of(17, 12),
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0,
                tipoAusencia = null
            ),
            pontos = emptyList(),
            ausencias = emptyList(),
            tipoAusencia = null,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = saldoMinutos
        )

}
