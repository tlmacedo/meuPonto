package br.com.tlmacedo.meuponto.worker

import androidx.work.ListenableWorker
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

/** C-61: o registro por localização também respeita o intervalo mínimo. */
class GeofenceWorkerTest {

    private val pontos = mockk<PontoRepository>(relaxed = true)

    private fun worker(): GeofenceWorker {
        val emprego = mockk<Emprego>(relaxed = true) {
            every { id } returns 1L
            every { isVisivel } returns true
        }
        val empregos = mockk<EmpregoRepository>(relaxed = true)
        val preferencias = mockk<PreferenciasRepository>(relaxed = true)
        coEvery { preferencias.obterEmpregoAtivoId() } returns 1L
        coEvery { empregos.buscarPorId(1L) } returns emprego
        return GeofenceWorker(mockk(relaxed = true), mockk(relaxed = true), pontos, empregos, preferencias)
    }

    @Test
    fun `com ponto proximo nao grava e termina sem repetir`() = runTest {
        val agora = LocalDateTime.now()
        coEvery { pontos.buscarPorEmpregoEPeriodo(1L, any(), any()) } returns listOf(
            Ponto(id = 1, empregoId = 1L, dataHora = agora, horaConsiderada = agora.toLocalTime())
        )

        val resultado = worker().doWork()

        assertEquals(ListenableWorker.Result.success(), resultado)
        coVerify(exactly = 0) { pontos.inserir(any()) }
    }

    @Test
    fun `sem conflito grava o ponto`() = runTest {
        coEvery { pontos.buscarPorEmpregoEPeriodo(1L, any(), any()) } returns emptyList()

        worker().doWork()

        coVerify(exactly = 1) { pontos.inserir(any()) }
    }
}
