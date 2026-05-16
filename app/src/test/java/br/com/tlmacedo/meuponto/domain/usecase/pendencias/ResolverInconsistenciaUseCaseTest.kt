package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import io.mockk.any
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ResolverInconsistenciaUseCaseTest {

    private lateinit var pontoRepository: PontoRepository
    private lateinit var useCase: ResolverInconsistenciaUseCase

    private val data = LocalDate.of(2026, 5, 5)
    private val empregoId = 1L

    @Before
    fun setup() {
        pontoRepository = mockk(relaxed = true)
        useCase = ResolverInconsistenciaUseCase(pontoRepository)
    }

    private fun ponto(id: Long, hora: String) = Ponto(
        id = id,
        empregoId = empregoId,
        dataHora = LocalDateTime.of(data, LocalTime.parse(hora)),
        horaConsiderada = LocalTime.parse(hora)
    )

    @Test
    fun `deve retornar Sucesso com zero pontos quando nao ha registros no dia`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns emptyList()

        val resultado = useCase(empregoId, data, "Justificativa de teste")
        assertTrue(resultado is ResolverInconsistenciaUseCase.Resultado.Sucesso)
        assertEquals(0, (resultado as ResolverInconsistenciaUseCase.Resultado.Sucesso).pontosAtualizados)
    }

    @Test
    fun `deve atualizar todos os pontos do dia com a justificativa`() = runTest {
        val pontos = listOf(ponto(1, "08:00"), ponto(2, "12:00"))
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns pontos

        val resultado = useCase(empregoId, data, "Justificativa válida")
        assertTrue(resultado is ResolverInconsistenciaUseCase.Resultado.Sucesso)
        assertEquals(2, (resultado as ResolverInconsistenciaUseCase.Resultado.Sucesso).pontosAtualizados)
        coVerify(exactly = 2) { pontoRepository.atualizar(any()) }
    }

    @Test
    fun `deve limpar justificativa quando texto e null`() = runTest {
        val pontos = listOf(ponto(1, "08:00"))
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns pontos

        val resultado = useCase(empregoId, data, null)
        assertTrue(resultado is ResolverInconsistenciaUseCase.Resultado.Sucesso)
    }

    @Test
    fun `deve limpar justificativa quando texto e em branco`() = runTest {
        val pontos = listOf(ponto(1, "08:00"))
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns pontos

        val resultado = useCase(empregoId, data, "   ")
        assertTrue(resultado is ResolverInconsistenciaUseCase.Resultado.Sucesso)
    }

    @Test
    fun `deve retornar Erro quando repositorio lanca excecao`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } throws RuntimeException("DB error")

        val resultado = useCase(empregoId, data, "Justificativa")
        assertTrue(resultado is ResolverInconsistenciaUseCase.Resultado.Erro)
        assertTrue((resultado as ResolverInconsistenciaUseCase.Resultado.Erro).mensagem.contains("Erro ao salvar"))
    }
}
