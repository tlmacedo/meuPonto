package br.com.tlmacedo.meuponto.domain.usecase.saldo

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class CalcularSaldoPeriodoUseCaseTest {

    private lateinit var useCase: CalcularSaldoPeriodoUseCase
    private val ajusteSaldoRepository: AjusteSaldoRepository = mockk()
    private val versaoJornadaRepository: VersaoJornadaRepository = mockk()
    private val calcularSaldoDiaUseCase: CalcularSaldoDiaUseCase = mockk()

    private val empregoId = 1L

    @Before
    fun setup() {
        useCase = CalcularSaldoPeriodoUseCase(
            ajusteSaldoRepository = ajusteSaldoRepository,
            versaoJornadaRepository = versaoJornadaRepository,
            calcularSaldoDiaUseCase = calcularSaldoDiaUseCase
        )
    }

    @Test
    fun `deve somar saldos diarios do periodo sem ajustes`() = runTest {
        val dataInicio = LocalDate.of(2024, 6, 3) // Segunda
        val dataFim = LocalDate.of(2024, 6, 5)    // Quarta

        val saldoSeg = criarSaldoDia(dataInicio, 60L)
        val saldoTer = criarSaldoDia(dataInicio.plusDays(1), -30L)
        val saldoQua = criarSaldoDia(dataInicio.plusDays(2), 0L)

        coEvery { calcularSaldoDiaUseCase(empregoId, dataInicio) } returns saldoSeg
        coEvery { calcularSaldoDiaUseCase(empregoId, dataInicio.plusDays(1)) } returns saldoTer
        coEvery { calcularSaldoDiaUseCase(empregoId, dataInicio.plusDays(2)) } returns saldoQua
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim) } returns emptyList()

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals(30L, resultado.saldoTotalMinutos.toLong())
    }

    @Test
    fun `deve incluir ajustes no calculo do periodo`() = runTest {
        val dataInicio = LocalDate.of(2024, 6, 3)
        val dataFim = LocalDate.of(2024, 6, 3)

        val saldo = criarSaldoDia(dataInicio, 0L)
        val ajuste = criarAjuste(empregoId, dataInicio, 120) // +2h

        coEvery { calcularSaldoDiaUseCase(empregoId, dataInicio) } returns saldo
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim) } returns listOf(ajuste)

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals(120L, resultado.saldoTotalMinutos.toLong())
    }

    @Test
    fun `deve incluir ajustes negativos no calculo`() = runTest {
        val dataInicio = LocalDate.of(2024, 6, 10)
        val dataFim = LocalDate.of(2024, 6, 10)

        val saldo = criarSaldoDia(dataInicio, 60L)
        val ajuste = criarAjuste(empregoId, dataInicio, -90) // -1h30

        coEvery { calcularSaldoDiaUseCase(empregoId, dataInicio) } returns saldo
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim) } returns listOf(ajuste)

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals(-30L, resultado.saldoTotalMinutos.toLong())
    }

    @Test
    fun `deve retornar zero para periodo de dia unico sem pontos e sem ajustes`() = runTest {
        val data = LocalDate.of(2024, 6, 10)
        val saldo = criarSaldoDia(data, 0L)

        coEvery { calcularSaldoDiaUseCase(empregoId, data) } returns saldo
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(empregoId, data, data) } returns emptyList()

        val resultado = useCase(empregoId, data, data)

        assertEquals(0L, resultado.saldoTotalMinutos.toLong())
    }

    @Test
    fun `deve acumular saldos positivos e negativos corretamente`() = runTest {
        val dataInicio = LocalDate.of(2024, 6, 3)
        val dataFim = LocalDate.of(2024, 6, 7)

        // 5 dias: +60, -30, +90, -60, +30 = +90 min no total
        val saldos = mapOf(
            dataInicio to 60L,
            dataInicio.plusDays(1) to -30L,
            dataInicio.plusDays(2) to 90L,
            dataInicio.plusDays(3) to -60L,
            dataInicio.plusDays(4) to 30L
        )
        saldos.forEach { (data, minutos) ->
            coEvery { calcularSaldoDiaUseCase(empregoId, data) } returns criarSaldoDia(data, minutos)
        }
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim) } returns emptyList()

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals(90L, resultado.saldoTotalMinutos.toLong())
    }

    private fun criarSaldoDia(data: LocalDate, saldoMinutos: Long): CalcularSaldoDiaUseCase.SaldoDia {
        return CalcularSaldoDiaUseCase.SaldoDia(
            data = data,
            trabalhadoMinutos = 480L + saldoMinutos,
            esperadoMinutos = 480L,
            saldoMinutos = saldoMinutos,
            intervaloRealMinutos = 60L,
            intervaloConsideradoMinutos = 60L,
            isDiaUtil = data.dayOfWeek.value <= 5,
            temAjusteTolerancia = false
        )
    }

    private fun criarAjuste(empregoId: Long, data: LocalDate, minutos: Int): AjusteSaldo =
        AjusteSaldo(
            empregoId = empregoId,
            data = data,
            minutos = minutos,
            justificativa = "Ajuste de teste"
        )
}
