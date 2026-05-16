package br.com.tlmacedo.meuponto.domain.usecase.feriado

import br.com.tlmacedo.meuponto.domain.model.feriado.AbrangenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class ObterFeriadosDaDataUseCaseTest {

    private lateinit var feriadoRepository: FeriadoRepository
    private lateinit var useCase: ObterFeriadosDaDataUseCase

    private val dataTeste = LocalDate.of(2026, 1, 1)
    private val empregoId = 1L

    @Before
    fun setup() {
        feriadoRepository = mockk(relaxed = true)
        useCase = ObterFeriadosDaDataUseCase(feriadoRepository)
        coEvery { feriadoRepository.buscarTodosAtivos() } returns emptyList()
    }

    private fun feriadoAnual(
        id: Long = 1L,
        nome: String = "Confraternização",
        dia: Int = 1,
        mes: Int = 1,
        tipo: TipoFeriado = TipoFeriado.NACIONAL,
        abrangencia: AbrangenciaFeriado = AbrangenciaFeriado.GLOBAL,
        empregoIdFeriado: Long? = null
    ) = Feriado(
        id = id,
        nome = nome,
        tipo = tipo,
        recorrencia = RecorrenciaFeriado.ANUAL,
        abrangencia = abrangencia,
        diaMes = MonthDay.of(mes, dia),
        empregoId = empregoIdFeriado,
        ativo = true
    )

    private fun feriadoUnico(
        id: Long = 2L,
        nome: String = "Eleições",
        data: LocalDate = dataTeste,
        abrangencia: AbrangenciaFeriado = AbrangenciaFeriado.GLOBAL
    ) = Feriado(
        id = id,
        nome = nome,
        tipo = TipoFeriado.FACULTATIVO,
        recorrencia = RecorrenciaFeriado.UNICO,
        abrangencia = abrangencia,
        dataEspecifica = data,
        ativo = true
    )

    @Test
    fun `deve retornar lista vazia quando nao ha feriados`() = runTest {
        val resultado = useCase(dataTeste, empregoId)
        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `deve retornar feriado anual que coincide com data`() = runTest {
        val feriado = feriadoAnual(dia = 1, mes = 1)
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        val resultado = useCase(LocalDate.of(2026, 1, 1), empregoId)
        assertEquals(1, resultado.size)
        assertEquals("Confraternização", resultado[0].nome)
    }

    @Test
    fun `nao deve retornar feriado anual em data diferente`() = runTest {
        val feriado = feriadoAnual(dia = 1, mes = 1)
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        val resultado = useCase(LocalDate.of(2026, 1, 2), empregoId)
        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `deve retornar feriado unico na data correta`() = runTest {
        val feriado = feriadoUnico(data = dataTeste)
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        val resultado = useCase(dataTeste, empregoId)
        assertEquals(1, resultado.size)
    }

    @Test
    fun `nao deve retornar feriado unico em data diferente`() = runTest {
        val feriado = feriadoUnico(data = dataTeste)
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        val resultado = useCase(dataTeste.plusDays(1), empregoId)
        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `deve retornar feriado global independente do emprego`() = runTest {
        val feriado = feriadoAnual(abrangencia = AbrangenciaFeriado.GLOBAL)
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        val resultado = useCase(LocalDate.of(2026, 1, 1), empregoId = 999L)
        assertEquals(1, resultado.size)
    }

    @Test
    fun `deve retornar feriado especifico do emprego correto`() = runTest {
        val feriado = feriadoAnual(
            abrangencia = AbrangenciaFeriado.EMPREGO_ESPECIFICO,
            empregoIdFeriado = empregoId
        )
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        val resultado = useCase(LocalDate.of(2026, 1, 1), empregoId)
        assertEquals(1, resultado.size)
    }

    @Test
    fun `nao deve retornar feriado especifico de outro emprego`() = runTest {
        val feriado = feriadoAnual(
            abrangencia = AbrangenciaFeriado.EMPREGO_ESPECIFICO,
            empregoIdFeriado = 99L
        )
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        val resultado = useCase(LocalDate.of(2026, 1, 1), empregoId)
        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `isFeriado deve retornar true quando ha feriado na data`() = runTest {
        val feriado = feriadoAnual(dia = 1, mes = 1)
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        assertTrue(useCase.isFeriado(LocalDate.of(2026, 1, 1), empregoId))
    }

    @Test
    fun `isFeriado deve retornar false quando nao ha feriado`() = runTest {
        assertFalse(useCase.isFeriado(dataTeste, empregoId))
    }

    @Test
    fun `getFeriadoPrincipal deve retornar null quando nao ha feriados`() = runTest {
        assertNull(useCase.getFeriadoPrincipal(dataTeste, empregoId))
    }

    @Test
    fun `getFeriadoPrincipal deve retornar o primeiro feriado`() = runTest {
        val feriado = feriadoAnual()
        coEvery { feriadoRepository.buscarTodosAtivos() } returns listOf(feriado)

        val principal = useCase.getFeriadoPrincipal(LocalDate.of(2026, 1, 1), empregoId)
        assertNotNull(principal)
    }
}
