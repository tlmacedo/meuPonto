package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.util.foto.ImageTrashManager
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** C-65: restaurar da lixeira respeita os 5 minutos entre pontos. */
class RestaurarPontoUseCaseTest {

    private val pontos = mockk<PontoRepository>(relaxUnitFun = true)
    private val auditoria = mockk<AuditLogRepository>(relaxed = true)
    private val lixeiraDeFotos = mockk<ImageTrashManager>(relaxed = true)
    private val useCase = RestaurarPontoUseCase(pontos, auditoria, lixeiraDeFotos, Gson(), mockk(relaxed = true))

    /** Pontos vivos, como o repositório devolveria (sem os excluídos). */
    private val vivos = mutableListOf<Ponto>()

    private fun ponto(id: Long, hora: Int, minuto: Int, excluido: Boolean = false) =
        LocalDateTime.of(2026, 12, 10, hora, minuto).let { dataHora ->
            Ponto(
                id = id,
                empregoId = 1,
                dataHora = dataHora,
                horaConsiderada = dataHora.toLocalTime(),
                isDeleted = excluido,
                fotoComprovantePath = "fotos/$id.jpg"
            )
        }

    private fun naLixeira(vararg excluidos: Ponto) {
        coEvery { pontos.buscarPorEmpregoEPeriodo(1, any(), any()) } answers { vivos.toList() }
        excluidos.forEach { excluido ->
            coEvery { pontos.buscarPorIdIncluindoDeletados(excluido.id) } returns excluido
            coEvery { pontos.atualizar(match { it.id == excluido.id }) } answers {
                vivos += firstArg<Ponto>()
            }
        }
    }

    @Test
    fun `nao restaura a menos de 5 minutos de outro ponto e a foto fica na lixeira`() = runTest {
        vivos += ponto(id = 1, hora = 12, minuto = 46)
        naLixeira(ponto(id = 2, hora = 12, minuto = 48, excluido = true))

        val erro = useCase(2).exceptionOrNull()

        assertTrue(erro is RestauracaoEmConflito)
        // A frase em português é conferida no TextosPontoFidelidadeTest; aqui, a chave e os argumentos.
        assertEquals(
            TextoPonto.RESTAURACAO_EM_CONFLITO.texto("12:46", 5L),
            (erro as RestauracaoEmConflito).texto
        )
        coVerify(exactly = 0) { pontos.atualizar(any()) }
        coVerify(exactly = 0) { lixeiraDeFotos.restoreFromTrash(any()) }
    }

    @Test
    fun `restaura com 5 minutos de distancia`() = runTest {
        vivos += ponto(id = 1, hora = 12, minuto = 46)
        naLixeira(ponto(id = 2, hora = 12, minuto = 51, excluido = true))

        assertTrue(useCase(2).isSuccess)
    }

    @Test
    fun `em lote conta os que ficaram na lixeira, inclusive conflito entre os proprios excluidos`() = runTest {
        naLixeira(
            ponto(id = 2, hora = 8, minuto = 0, excluido = true),
            ponto(id = 3, hora = 8, minuto = 2, excluido = true),
            ponto(id = 4, hora = 12, minuto = 0, excluido = true)
        )

        val resultado = useCase.restaurarMultiplos(listOf(2L, 3L, 4L)).getOrThrow()

        assertEquals(ResultadoRestauracao(restaurados = 2, emConflito = 1), resultado)
    }
}
