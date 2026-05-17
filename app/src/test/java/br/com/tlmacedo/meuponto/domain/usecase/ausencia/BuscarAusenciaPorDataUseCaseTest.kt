package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.consulta.BuscarAusenciaPorDataUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class BuscarAusenciaPorDataUseCaseTest {

    private lateinit var useCase: BuscarAusenciaPorDataUseCase
    private val ausenciaRepository: AusenciaRepository = mockk()

    private val empregoId = 1L
    private val data = LocalDate.of(2024, 6, 10)

    @Before
    fun setup() {
        useCase = BuscarAusenciaPorDataUseCase(ausenciaRepository)
    }

    @Test
    fun `deve retornar resultado sem ausencia quando repositorio retornar lista vazia`() = runTest {
        coEvery { ausenciaRepository.buscarPorData(empregoId, data) } returns emptyList()

        val resultado = useCase(empregoId, data)

        assertFalse(resultado.temAusencia)
        assertNull(resultado.ausencia)
        assertNull(resultado.tipoAusencia)
        assertTrue(resultado.isDiaNormal)
    }

    @Test
    fun `deve retornar ausencia ativa quando existir no dia`() = runTest {
        val ausencia = Ausencia(
            id = 1L,
            empregoId = empregoId,
            tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2024, 6, 10),
            dataFim = LocalDate.of(2024, 6, 20),
            ativo = true
        )

        coEvery { ausenciaRepository.buscarPorData(empregoId, data) } returns listOf(ausencia)

        val resultado = useCase(empregoId, data)

        assertTrue(resultado.temAusencia)
        assertEquals(ausencia, resultado.ausencia)
        assertEquals(TipoAusencia.Ferias, resultado.tipoAusencia)
        assertFalse(resultado.isDiaNormal)
    }

    @Test
    fun `deve ignorar ausencias inativas`() = runTest {
        val ausenciaInativa = Ausencia(
            id = 1L,
            empregoId = empregoId,
            tipo = TipoAusencia.Atestado,
            dataInicio = data,
            dataFim = data,
            ativo = false
        )

        coEvery { ausenciaRepository.buscarPorData(empregoId, data) } returns listOf(ausenciaInativa)

        val resultado = useCase(empregoId, data)

        assertFalse(resultado.temAusencia)
        assertNull(resultado.ausencia)
        assertTrue(resultado.isDiaNormal)
    }

    @Test
    fun `deve retornar primeira ausencia ativa quando houver multiplas`() = runTest {
        val primeira = Ausencia(
            id = 1L,
            empregoId = empregoId,
            tipo = TipoAusencia.Ferias,
            dataInicio = data,
            dataFim = data,
            ativo = true
        )
        val segunda = Ausencia(
            id = 2L,
            empregoId = empregoId,
            tipo = TipoAusencia.Atestado,
            dataInicio = data,
            dataFim = data,
            ativo = true
        )

        coEvery { ausenciaRepository.buscarPorData(empregoId, data) } returns listOf(primeira, segunda)

        val resultado = useCase(empregoId, data)

        assertTrue(resultado.temAusencia)
        assertEquals(primeira.id, resultado.ausencia?.id)
    }

    @Test
    fun `deve observar ausencia reativamente e retornar resultado sem ausencia`() = runTest {
        every { ausenciaRepository.observarPorData(empregoId, data) } returns flowOf(emptyList())

        val resultado = useCase.observar(empregoId, data).first()

        assertFalse(resultado.temAusencia)
        assertTrue(resultado.isDiaNormal)
    }

    @Test
    fun `deve observar ausencia reativamente e retornar ausencia ativa`() = runTest {
        val ausencia = Ausencia(
            id = 3L,
            empregoId = empregoId,
            tipo = TipoAusencia.DayOff,
            dataInicio = data,
            dataFim = data,
            ativo = true
        )

        every { ausenciaRepository.observarPorData(empregoId, data) } returns flowOf(listOf(ausencia))

        val resultado = useCase.observar(empregoId, data).first()

        assertTrue(resultado.temAusencia)
        assertEquals(TipoAusencia.DayOff, resultado.tipoAusencia)
    }
}
