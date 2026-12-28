package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.texto.texto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ExcluirAjusteUseCaseTest {

    private lateinit var ajusteSaldoRepository: AjusteSaldoRepository
    private lateinit var useCase: ExcluirAjusteUseCase

    @Before
    fun setup() {
        ajusteSaldoRepository = mockk(relaxed = true)
        useCase = ExcluirAjusteUseCase(ajusteSaldoRepository, VerificarAjusteEditavelUseCase(mockk(relaxed = true)))
    }

    private fun ajuste(id: Long) = AjusteSaldo(
        id = id,
        empregoId = 1L,
        data = LocalDate.now(),
        minutos = 60,
        justificativa = "Justificativa teste"
    )

    @Test
    fun `deve retornar Sucesso quando ajuste existe e e excluido`() = runTest {
        coEvery { ajusteSaldoRepository.buscarPorId(1L) } returns ajuste(1L)

        val resultado = useCase(1L)
        assertTrue(resultado is ExcluirAjusteUseCase.Resultado.Sucesso)
    }

    @Test
    fun `deve chamar excluir no repositorio quando ajuste encontrado`() = runTest {
        val ajuste = ajuste(1L)
        coEvery { ajusteSaldoRepository.buscarPorId(1L) } returns ajuste

        useCase(1L)
        coVerify { ajusteSaldoRepository.excluir(ajuste) }
    }

    @Test
    fun `deve retornar NaoEncontrado quando ajuste nao existe`() = runTest {
        coEvery { ajusteSaldoRepository.buscarPorId(99L) } returns null

        val resultado = useCase(99L)
        assertTrue(resultado is ExcluirAjusteUseCase.Resultado.NaoEncontrado)
        org.junit.Assert.assertEquals(99L, (resultado as ExcluirAjusteUseCase.Resultado.NaoEncontrado).ajusteId)
    }

    @Test
    fun `deve retornar Erro quando repositorio lanca excecao`() = runTest {
        coEvery { ajusteSaldoRepository.buscarPorId(1L) } returns ajuste(1L)
        coEvery { ajusteSaldoRepository.excluir(any()) } throws RuntimeException("DB error")

        val resultado = useCase(1L)
        assertTrue(resultado is ExcluirAjusteUseCase.Resultado.Erro)
        // Texto fixo do domínio, sem vazar o detalhe interno da exceção ("DB error").
        assertEquals(
            ExcluirAjusteUseCase.Resultado.Erro(TextoAjuste.EXCLUSAO_FALHOU.texto()),
            resultado
        )
    }
}
