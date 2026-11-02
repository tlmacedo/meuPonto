package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** Falha de leitura de preferência mantém o último valor e a observação segue viva. */
class HistoryPreferenciasObservadorTest {

    @Test
    fun `leitura que falha uma vez mantem o ultimo valor e volta a observar`() = runTest(kotlinx.coroutines.test.UnconfinedTestDispatcher()) {
        val preferencias = mockk<PreferenciasRepository>(relaxed = true)
        var assinaturas = 0
        every { preferencias.observarHistoricoVisualizacaoCalendario() } returns flow {
            if (assinaturas++ == 0) {
                emit(true)
                throw IOException("leitura falhou")
            }
            emit(false)
        }
        every { preferencias.observarResumoPeriodoItensVisiveis() } returns flowOf(emptySet())
        every { preferencias.observarResumoPeriodoOrdemItens() } returns flowOf(emptyList())
        every { preferencias.observarDicaArrastarResumoVista() } returns flowOf(false)

        var estado = HistoryUiState(visualizacaoCalendario = false)
        val historico = mutableListOf<Boolean>()
        HistoryPreferenciasObservador(
            preferencias, backgroundScope,
            { transformar -> estado = transformar(estado); historico += estado.visualizacaoCalendario },
            { false }
        ).iniciar()

        advanceTimeBy(1_500)
        runCurrent()

        // Emitiu true, a falha não derrubou nada (o valor ficou) e a reassinatura trouxe false.
        assertTrue(historico.contains(true))
        assertFalse(estado.visualizacaoCalendario)
    }
}
