package br.com.tlmacedo.meuponto.domain.usecase.feriado

import br.com.tlmacedo.meuponto.data.remote.api.BrasilApiService
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/** A importação não devolve frase (a tela escolhe a mensagem fixa, C-88) e nunca engole o cancelamento. */
class ImportarFeriadosNacionaisUseCaseTest {

    private val api = mockk<BrasilApiService>()
    private val repository = mockk<FeriadoRepository>(relaxed = true)
    private val useCase = ImportarFeriadosNacionaisUseCase(api, repository)

    @Test
    fun `falha de IO vira Erro sem frase e com a excecao preservada`() = runTest {
        val falha = IOException("socket reset 10.0.0.1")
        coEvery { api.buscarFeriadosNacionais(any()) } throws falha

        val resultado = useCase(forcarReimportacao = true)

        assertTrue(resultado is ImportarFeriadosNacionaisUseCase.Resultado.Erro)
        resultado as ImportarFeriadosNacionaisUseCase.Resultado.Erro
        assertSame(falha, resultado.exception)
    }

    @Test
    fun `resposta de erro da API tambem vira Erro`() = runTest {
        coEvery { api.buscarFeriadosNacionais(any()) } returns
            Response.error(500, "falha interna".toResponseBody())

        val resultado = useCase(forcarReimportacao = true)

        assertTrue(resultado is ImportarFeriadosNacionaisUseCase.Resultado.Erro)
    }

    @Test
    fun `cancelamento e relancado`() = runTest {
        coEvery { api.buscarFeriadosNacionais(any()) } throws CancellationException("cancelado")

        assertThrows(CancellationException::class.java) {
            kotlinx.coroutines.runBlocking { useCase(forcarReimportacao = true) }
        }
    }
}
