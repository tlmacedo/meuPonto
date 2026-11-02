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

/** A importação mostra ao usuário só uma mensagem fixa e nunca engole o cancelamento. */
class ImportarFeriadosNacionaisUseCaseTest {

    private val api = mockk<BrasilApiService>()
    private val repository = mockk<FeriadoRepository>(relaxed = true)
    private val useCase = ImportarFeriadosNacionaisUseCase(api, repository)

    private val mensagemFixa = "Não foi possível importar os feriados. Verifique a conexão e tente de novo."

    @Test
    fun `falha de IO vira Erro com mensagem fixa e a excecao preservada`() = runTest {
        val falha = IOException("socket reset 10.0.0.1")
        coEvery { api.buscarFeriadosNacionais(any()) } throws falha

        val resultado = useCase(forcarReimportacao = true)

        assertTrue(resultado is ImportarFeriadosNacionaisUseCase.Resultado.Erro)
        resultado as ImportarFeriadosNacionaisUseCase.Resultado.Erro
        assertEquals(mensagemFixa, resultado.mensagem)
        assertFalse(resultado.mensagem.contains("socket"))
        assertSame(falha, resultado.exception)
    }

    @Test
    fun `resposta de erro da API tambem usa a mensagem fixa`() = runTest {
        coEvery { api.buscarFeriadosNacionais(any()) } returns
            Response.error(500, "falha interna".toResponseBody())

        val resultado = useCase(forcarReimportacao = true)

        resultado as ImportarFeriadosNacionaisUseCase.Resultado.Erro
        assertEquals(mensagemFixa, resultado.mensagem)
    }

    @Test
    fun `cancelamento e relancado`() = runTest {
        coEvery { api.buscarFeriadosNacionais(any()) } throws CancellationException("cancelado")

        assertThrows(CancellationException::class.java) {
            kotlinx.coroutines.runBlocking { useCase(forcarReimportacao = true) }
        }
    }
}
