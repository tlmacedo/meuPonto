package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

/** C-61: widget e relógio não registram perto de outro ponto e dizem o motivo. */
class RegistrarPontoSemUiUseCaseTest {

    @Test
    fun `intervalo minimo pede para abrir o app com o motivo`() = runTest {
        val preferencias = mockk<PreferenciasRepository>()
        val configuracoes = mockk<ConfiguracaoEmpregoRepository>()
        val versoes = mockk<VersaoJornadaRepository>()
        val registrar = mockk<RegistrarPontoUseCase>()
        coEvery { preferencias.obterEmpregoAtivoId() } returns 1L
        coEvery { configuracoes.buscarPorEmpregoId(1L) } returns null
        coEvery { versoes.buscarPorEmpregoEData(1L, any()) } returns null
        val existente = Ponto(
            id = 1, empregoId = 1L, dataHora = LocalDateTime.now(),
            horaConsiderada = LocalDateTime.now().toLocalTime()
        )
        coEvery { registrar(any()) } returns RegistrarPontoUseCase.Resultado.IntervaloMinimo(
            ConflitoIntervalo(existente, TipoPonto.ENTRADA, 2)
        )
        val useCase = RegistrarPontoSemUiUseCase(
            preferencias, configuracoes, versoes, registrar,
            mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
            mockk(relaxed = true), mockk(relaxed = true)
        )

        val resultado = useCase(registroRapidoHabilitado = false)

        assertEquals(
            RegistrarPontoSemUiUseCase.Resultado.PrecisaAbrirApp(
                RegistrarPontoSemUiUseCase.Motivo.INTERVALO_MINIMO
            ),
            resultado
        )
    }
}
