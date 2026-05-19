package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ListarAjustesUseCaseTest {

    private lateinit var ajusteSaldoRepository: AjusteSaldoRepository
    private lateinit var useCase: ListarAjustesUseCase

    private val inicio = LocalDate.of(2026, 1, 1)
    private val fim = LocalDate.of(2026, 1, 31)

    @Before
    fun setup() {
        ajusteSaldoRepository = mockk(relaxed = true)
        useCase = ListarAjustesUseCase(ajusteSaldoRepository)
    }

    private fun ajuste(id: Long, minutos: Int, data: LocalDate = LocalDate.of(2026, 1, 15)) =
        AjusteSaldo(
            id = id,
            empregoId = 1L,
            data = data,
            minutos = minutos,
            justificativa = "Justificativa teste"
        )

    @Test
    fun `deve retornar todos os ajustes quando tipo e TODOS`() = runTest {
        val ajustes = listOf(ajuste(1, 60), ajuste(2, -30))
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(1L, inicio, fim) } returns ajustes

        val resultado = useCase(1L, inicio, fim, ListarAjustesUseCase.TipoAjuste.TODOS)
        assertEquals(2, resultado.size)
    }

    @Test
    fun `deve retornar somente creditos quando tipo e CREDITOS`() = runTest {
        val ajustes = listOf(ajuste(1, 60), ajuste(2, -30), ajuste(3, 120))
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(1L, inicio, fim) } returns ajustes

        val resultado = useCase(1L, inicio, fim, ListarAjustesUseCase.TipoAjuste.CREDITOS)
        assertEquals(2, resultado.size)
        assertTrue(resultado.all { it.minutos > 0 })
    }

    @Test
    fun `deve retornar somente debitos quando tipo e DEBITOS`() = runTest {
        val ajustes = listOf(ajuste(1, 60), ajuste(2, -30), ajuste(3, -90))
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(1L, inicio, fim) } returns ajustes

        val resultado = useCase(1L, inicio, fim, ListarAjustesUseCase.TipoAjuste.DEBITOS)
        assertEquals(2, resultado.size)
        assertTrue(resultado.all { it.minutos < 0 })
    }

    @Test
    fun `deve retornar lista vazia quando nao ha ajustes`() = runTest {
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(1L, inicio, fim) } returns emptyList()

        val resultado = useCase(1L, inicio, fim)
        assertEquals(0, resultado.size)
    }

    @Test
    fun `resumo deve calcular totais corretamente`() = runTest {
        val ajustes = listOf(ajuste(1, 60), ajuste(2, 120), ajuste(3, -30))
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(1L, inicio, fim) } returns ajustes

        val resumo = useCase.resumo(1L, inicio, fim)
        assertEquals(3, resumo.totalAjustes)
        assertEquals(180, resumo.totalCreditos.totalMinutos)
        assertEquals(-30, resumo.totalDebitos.totalMinutos)
        assertEquals(150, resumo.saldoTotal.totalMinutos)
    }

    @Test
    fun `agrupadoPorMes deve agrupar ajustes pelo mes`() = runTest {
        val ajustes = listOf(
            ajuste(1, 60, LocalDate.of(2026, 1, 10)),
            ajuste(2, 30, LocalDate.of(2026, 1, 20)),
            ajuste(3, 90, LocalDate.of(2026, 2, 5))
        )
        val inicioAlargado = LocalDate.of(2026, 1, 1)
        val fimAlargado = LocalDate.of(2026, 2, 28)
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(1L, inicioAlargado, fimAlargado) } returns ajustes

        val agrupados = useCase.agrupadoPorMes(1L, inicioAlargado, fimAlargado)
        assertEquals(2, agrupados.size)
        assertTrue(agrupados.containsKey("2026-01"))
        assertTrue(agrupados.containsKey("2026-02"))
        assertEquals(2, agrupados["2026-01"]!!.size)
        assertEquals(1, agrupados["2026-02"]!!.size)
    }

    @Test
    fun `porDia deve buscar ajustes somente do dia especificado`() = runTest {
        val dia = LocalDate.of(2026, 1, 15)
        val ajustes = listOf(ajuste(1, 60, dia))
        coEvery { ajusteSaldoRepository.buscarPorPeriodo(1L, dia, dia) } returns ajustes

        val resultado = useCase.porDia(1L, dia)
        assertEquals(1, resultado.size)
    }
}
