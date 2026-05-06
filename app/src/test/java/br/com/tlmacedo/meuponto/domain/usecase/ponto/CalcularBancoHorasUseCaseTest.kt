package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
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
        obterResumoDiaCompletoUseCase = mockk()

        useCase = CalcularBancoHorasUseCase(
            pontoRepository = pontoRepository,
            fechamentoPeriodoRepository = fechamentoPeriodoRepository,
            ajusteSaldoRepository = ajusteSaldoRepository,
            ausenciaRepository = ausenciaRepository,
            feriadoRepository = feriadoRepository,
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

}
