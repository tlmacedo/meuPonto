package br.com.tlmacedo.meuponto.domain.usecase.saldo

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class CalcularSaldoSemanalUseCaseTest {

    private lateinit var useCase: CalcularSaldoSemanalUseCase
    private val calcularSaldoDiaUseCase: CalcularSaldoDiaUseCase = mockk()
    private val versaoJornadaRepository: VersaoJornadaRepository = mockk()

    private val empregoId = 1L

    @Before
    fun setup() {
        useCase = CalcularSaldoSemanalUseCase(
            calcularSaldoDiaUseCase = calcularSaldoDiaUseCase,
            versaoJornadaRepository = versaoJornadaRepository
        )
    }

    @Test
    fun `deve calcular semana que comeca na segunda quando versao define segunda como inicio`() = runTest {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = LocalDate.of(2024, 1, 1),
            primeiroDiaSemana = DiaSemana.SEGUNDA
        )
        // Usando uma semana passada para evitar filtro de "hoje"
        val dataReferencia = LocalDate.of(2024, 6, 12) // Quarta-feira (semana: 10/06 a 16/06)
        val segunda = LocalDate.of(2024, 6, 10)

        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versao

        (0..6).forEach { offset ->
            coEvery {
                calcularSaldoDiaUseCase(empregoId, segunda.plusDays(offset.toLong()))
            } returns criarSaldoDia(segunda.plusDays(offset.toLong()), 60L)
        }

        val resultado = useCase(empregoId, dataReferencia)

        assertEquals(segunda, resultado.dataInicio)
        assertEquals(segunda.plusDays(6), resultado.dataFim)
    }

    @Test
    fun `deve retornar zero quando nao houver pontos na semana`() = runTest {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = LocalDate.of(2024, 1, 1),
            primeiroDiaSemana = DiaSemana.SEGUNDA
        )
        val dataReferencia = LocalDate.of(2024, 6, 12)
        val segunda = LocalDate.of(2024, 6, 10)

        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versao

        (0..6).forEach { offset ->
            coEvery {
                calcularSaldoDiaUseCase(empregoId, segunda.plusDays(offset.toLong()))
            } returns criarSaldoDia(segunda.plusDays(offset.toLong()), 0L, trabalhadoMinutos = 0L)
        }

        val resultado = useCase(empregoId, dataReferencia)

        assertEquals(0L, resultado.trabalhadoMinutos)
    }

    @Test
    fun `deve usar segunda como padrao quando versao for nula`() = runTest {
        val dataReferencia = LocalDate.of(2024, 6, 12) // Quarta
        val segunda = LocalDate.of(2024, 6, 10)

        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns null

        (0..6).forEach { offset ->
            coEvery {
                calcularSaldoDiaUseCase(empregoId, segunda.plusDays(offset.toLong()))
            } returns criarSaldoDia(segunda.plusDays(offset.toLong()), 0L, trabalhadoMinutos = 0L)
        }

        val resultado = useCase(empregoId, dataReferencia)

        assertEquals(segunda, resultado.dataInicio)
    }

    @Test
    fun `deve contar corretamente dias trabalhados`() = runTest {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = LocalDate.of(2024, 1, 1),
            primeiroDiaSemana = DiaSemana.SEGUNDA
        )
        val dataReferencia = LocalDate.of(2024, 6, 12)
        val segunda = LocalDate.of(2024, 6, 10)

        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versao

        // Segunda a sexta com trabalho, sábado e domingo sem
        (0..4).forEach { offset ->
            coEvery {
                calcularSaldoDiaUseCase(empregoId, segunda.plusDays(offset.toLong()))
            } returns criarSaldoDia(segunda.plusDays(offset.toLong()), 0L, trabalhadoMinutos = 480L)
        }
        (5..6).forEach { offset ->
            coEvery {
                calcularSaldoDiaUseCase(empregoId, segunda.plusDays(offset.toLong()))
            } returns criarSaldoDia(segunda.plusDays(offset.toLong()), 0L, trabalhadoMinutos = 0L)
        }

        val resultado = useCase(empregoId, dataReferencia)

        assertEquals(5, resultado.diasTrabalhados)
    }

    @Test
    fun `deve acumular saldo positivo e negativo corretamente`() = runTest {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = LocalDate.of(2024, 1, 1),
            primeiroDiaSemana = DiaSemana.SEGUNDA
        )
        val dataReferencia = LocalDate.of(2024, 6, 12)
        val segunda = LocalDate.of(2024, 6, 10)

        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versao

        val saldosPorDia = mapOf(
            0L to 60L,   // +60 min (seg)
            1L to -30L,  // -30 min (ter)
            2L to 90L,   // +90 min (qua)
            3L to 0L,    // 0 min (qui)
            4L to -15L,  // -15 min (sex)
            5L to 0L,    // sáb
            6L to 0L     // dom
        )

        saldosPorDia.forEach { (offset, saldo) ->
            coEvery {
                calcularSaldoDiaUseCase(empregoId, segunda.plusDays(offset))
            } returns criarSaldoDia(segunda.plusDays(offset), saldo)
        }

        val resultado = useCase(empregoId, dataReferencia)

        // 60 - 30 + 90 + 0 - 15 + 0 + 0 = 105
        assertEquals(105L, resultado.saldoMinutos)
    }

    private fun criarSaldoDia(
        data: LocalDate,
        saldoMinutos: Long,
        trabalhadoMinutos: Long = if (saldoMinutos >= 0) 480L + saldoMinutos else 480L + saldoMinutos
    ): CalcularSaldoDiaUseCase.SaldoDia = CalcularSaldoDiaUseCase.SaldoDia(
        data = data,
        trabalhadoMinutos = trabalhadoMinutos,
        esperadoMinutos = 480L,
        saldoMinutos = saldoMinutos,
        intervaloRealMinutos = 60L,
        intervaloConsideradoMinutos = 60L,
        isDiaUtil = data.dayOfWeek.value <= 5,
        temAjusteTolerancia = false
    )
}
