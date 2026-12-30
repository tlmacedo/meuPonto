package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import br.com.tlmacedo.meuponto.domain.texto.texto

class ResolverInconsistenciaUseCaseTest {

    private lateinit var pontoRepository: PontoRepository
    private lateinit var justificativaDiaRepository: JustificativaDiaRepository
    private lateinit var useCase: ResolverInconsistenciaUseCase

    private val data = LocalDate.of(2026, 5, 5)
    private val empregoId = 1L

    @Before
    fun setup() {
        pontoRepository = mockk(relaxed = true)
        justificativaDiaRepository = mockk(relaxed = true)
        useCase = ResolverInconsistenciaUseCase(pontoRepository, justificativaDiaRepository)
    }

    private fun ponto(id: Long, hora: String) = Ponto(
        id = id,
        empregoId = empregoId,
        dataHora = LocalDateTime.of(data, LocalTime.parse(hora)),
        horaConsiderada = LocalTime.parse(hora)
    )

    @Test
    fun `sem pontos e com texto salva a justificativa do dia e devolve Sucesso 1`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns emptyList()

        val resultado = useCase(empregoId, data, "  Atestado médico  ")

        assertEquals(ResolverInconsistenciaUseCase.Resultado.Sucesso(1), resultado)
        coVerify(exactly = 1) { justificativaDiaRepository.salvar(empregoId, data, "Atestado médico") }
        coVerify(exactly = 0) { justificativaDiaRepository.desfazer(any(), any()) }
    }

    @Test
    fun `sem pontos e com texto novo substitui a justificativa anterior`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns emptyList()

        useCase(empregoId, data, "Primeiro motivo")
        useCase(empregoId, data, "Segundo motivo")

        coVerify(exactly = 1) { justificativaDiaRepository.salvar(empregoId, data, "Primeiro motivo") }
        coVerify(exactly = 1) { justificativaDiaRepository.salvar(empregoId, data, "Segundo motivo") }
    }

    @Test
    fun `sem pontos e com texto em branco desfaz a justificativa e devolve Sucesso 0`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns emptyList()

        val resultado = useCase(empregoId, data, "   ")

        assertEquals(ResolverInconsistenciaUseCase.Resultado.Sucesso(0), resultado)
        coVerify(exactly = 1) { justificativaDiaRepository.desfazer(empregoId, data) }
        coVerify(exactly = 0) { justificativaDiaRepository.salvar(any(), any(), any()) }
    }

    @Test
    fun `sem pontos e com texto nulo desfaz a justificativa e devolve Sucesso 0`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns emptyList()

        val resultado = useCase(empregoId, data, null)

        assertEquals(ResolverInconsistenciaUseCase.Resultado.Sucesso(0), resultado)
        coVerify(exactly = 1) { justificativaDiaRepository.desfazer(empregoId, data) }
    }

    @Test
    fun `com pontos nao toca na tabela de justificativas do dia`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns listOf(ponto(1, "08:00"))

        useCase(empregoId, data, "Motivo")
        useCase(empregoId, data, null)

        verify { justificativaDiaRepository wasNot io.mockk.Called }
    }

    @Test
    fun `falha ao salvar a justificativa do dia vira Erro em portugues`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns emptyList()
        coEvery { justificativaDiaRepository.salvar(any(), any(), any()) } throws RuntimeException("disco cheio")

        val resultado = useCase(empregoId, data, "Motivo")

        assertTrue(resultado is ResolverInconsistenciaUseCase.Resultado.Erro)
        assertEquals(
            TextoPendencias.JUSTIFICATIVA_NAO_SALVA.texto(),
            (resultado as ResolverInconsistenciaUseCase.Resultado.Erro).texto
        )
    }

    @Test
    fun `falha ao desfazer a justificativa do dia vira Erro em portugues`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns emptyList()
        coEvery { justificativaDiaRepository.desfazer(any(), any()) } throws RuntimeException("disco cheio")

        val resultado = useCase(empregoId, data, null)

        assertTrue(resultado is ResolverInconsistenciaUseCase.Resultado.Erro)
        assertEquals(
            TextoPendencias.JUSTIFICATIVA_NAO_SALVA.texto(),
            (resultado as ResolverInconsistenciaUseCase.Resultado.Erro).texto
        )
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
        assertEquals(
            TextoPendencias.JUSTIFICATIVA_NAO_SALVA.texto(),
            (resultado as ResolverInconsistenciaUseCase.Resultado.Erro).texto
        )
    }

    @Test
    fun `excecao vira mensagem fixa sem texto tecnico`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } throws IllegalStateException("SQLITE boom")

        val resultado = useCase(empregoId, data, "x")

        assertEquals(
            ResolverInconsistenciaUseCase.Resultado.Erro(TextoPendencias.JUSTIFICATIVA_NAO_SALVA.texto()),
            resultado
        )
    }

    @Test
    fun `cancelamento e relancado e nao vira Erro`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } throws
            kotlin.coroutines.cancellation.CancellationException("cancelado")

        val r = runCatching { useCase(empregoId, data, "x") }

        assertTrue(r.exceptionOrNull() is kotlin.coroutines.cancellation.CancellationException)
    }
}
