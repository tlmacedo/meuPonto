package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.consulta.ListarAusenciasUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ListarAusenciasUseCaseTest {

    private lateinit var useCase: ListarAusenciasUseCase
    private val ausenciaRepository: AusenciaRepository = mockk()

    private val empregoId = 1L

    @Before
    fun setup() {
        useCase = ListarAusenciasUseCase(ausenciaRepository)
    }

    @Test
    fun `porEmprego deve retornar ausencias ativas do emprego`() = runTest {
        val ausencias = listOf(
            criarAusencia(1, TipoAusencia.Ferias),
            criarAusencia(2, TipoAusencia.Atestado)
        )

        coEvery { ausenciaRepository.buscarAtivasPorEmprego(empregoId) } returns ausencias

        val resultado = useCase.porEmprego(empregoId)

        assertEquals(2, resultado.size)
    }

    @Test
    fun `porEmprego deve retornar lista vazia quando nao houver ausencias`() = runTest {
        coEvery { ausenciaRepository.buscarAtivasPorEmprego(empregoId) } returns emptyList()

        val resultado = useCase.porEmprego(empregoId)

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `porMes deve retornar ausencias do mes especificado`() = runTest {
        val mes = YearMonth.of(2024, 6)
        val ausencias = listOf(criarAusencia(1, TipoAusencia.Ferias))

        coEvery { ausenciaRepository.buscarPorMes(empregoId, mes) } returns ausencias

        val resultado = useCase.porMes(empregoId, mes)

        assertEquals(1, resultado.size)
    }

    @Test
    fun `porTipo deve filtrar ausencias pelo tipo especificado`() = runTest {
        val ausenciaFerias = criarAusencia(1, TipoAusencia.Ferias)

        coEvery {
            ausenciaRepository.buscarPorTipo(empregoId, TipoAusencia.Ferias)
        } returns listOf(ausenciaFerias)

        val resultado = useCase.porTipo(empregoId, TipoAusencia.Ferias)

        assertEquals(1, resultado.size)
        assertEquals(TipoAusencia.Ferias, resultado.first().tipo)
    }

    @Test
    fun `porAno deve retornar ausencias do ano especificado`() = runTest {
        val ausencias = listOf(
            criarAusencia(1, TipoAusencia.Atestado, LocalDate.of(2024, 3, 5)),
            criarAusencia(2, TipoAusencia.Ferias, LocalDate.of(2024, 7, 1))
        )

        coEvery { ausenciaRepository.buscarPorAno(empregoId, 2024) } returns ausencias

        val resultado = useCase.porAno(empregoId, 2024)

        assertEquals(2, resultado.size)
    }

    private fun criarAusencia(
        id: Long,
        tipo: TipoAusencia,
        data: LocalDate = LocalDate.of(2024, 6, 1)
    ): Ausencia = Ausencia(
        id = id,
        empregoId = empregoId,
        tipo = tipo,
        dataInicio = data,
        dataFim = data,
        ativo = true
    )
}
