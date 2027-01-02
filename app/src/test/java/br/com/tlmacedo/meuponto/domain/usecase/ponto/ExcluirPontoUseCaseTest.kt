package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.util.foto.ImageTrashManager
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** C-68: se o ponto não pôde ser marcado, a foto não pode ter saído do lugar. C-151: o motivo vai para a auditoria. */
class ExcluirPontoUseCaseTest {

    @Test
    fun `falha ao marcar o ponto nao move a foto`() = runTest {
        val pontos = mockk<PontoRepository>(relaxUnitFun = true)
        val fotos = mockk<ImageTrashManager>(relaxed = true)
        val dataHora = LocalDateTime.of(2026, 12, 10, 8, 0)
        coEvery { pontos.buscarPorId(1) } returns Ponto(
            id = 1, empregoId = 1, dataHora = dataHora, horaConsiderada = dataHora.toLocalTime(),
            fotoComprovantePath = "a.jpg"
        )
        coEvery { pontos.softDelete(1) } throws IllegalStateException("banco")
        val useCase = ExcluirPontoUseCase(pontos, mockk(relaxed = true), fotos, Gson(), mockk(relaxed = true))

        val resultado = useCase(ExcluirPontoUseCase.Parametros(1, "engano"))

        assertTrue(resultado is ExcluirPontoUseCase.Resultado.Erro)
        coVerify(exactly = 0) { fotos.moveToTrash(any(), any(), any()) }
    }

    @Test
    fun `falha ao ler o ponto vira erro em vez de derrubar quem chamou`() = runTest {
        val pontos = mockk<PontoRepository>()
        coEvery { pontos.buscarPorId(1) } throws IllegalStateException("banco")
        val useCase = ExcluirPontoUseCase(pontos, mockk(relaxed = true), mockk(relaxed = true), Gson(), mockk(relaxed = true))

        val resultado = useCase(ExcluirPontoUseCase.Parametros(1, "engano"))

        assertTrue(resultado is ExcluirPontoUseCase.Resultado.Erro)
    }

    @Test
    fun `o motivo da exclusao chega ao registro de auditoria`() = runTest {
        val dataHora = LocalDateTime.of(2026, 12, 10, 8, 0)
        val pontos = mockk<PontoRepository>(relaxUnitFun = true)
        coEvery { pontos.buscarPorId(1) } returns Ponto(
            id = 1, empregoId = 1, dataHora = dataHora, horaConsiderada = dataHora.toLocalTime()
        )
        val auditoria = mockk<AuditLogRepository>(relaxed = true)
        val registro = slot<AuditLog>()
        coEvery { auditoria.inserir(capture(registro)) } returns 1L
        val useCase = ExcluirPontoUseCase(pontos, auditoria, mockk(relaxed = true), Gson(), mockk(relaxed = true))

        val resultado = useCase(ExcluirPontoUseCase.Parametros(1, "Registro em duplicidade"))

        assertTrue(resultado is ExcluirPontoUseCase.Resultado.Sucesso)
        assertEquals("Registro em duplicidade", registro.captured.motivo)
        assertEquals(AcaoAuditoria.DELETE, registro.captured.acao)
        assertEquals(1L, registro.captured.entidadeId)
    }
}
