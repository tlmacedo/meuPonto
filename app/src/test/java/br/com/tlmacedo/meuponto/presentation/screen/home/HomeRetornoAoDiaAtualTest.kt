package br.com.tlmacedo.meuponto.presentation.screen.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** CHM-20261113-B0A07551: a Home volta para hoje ao reabrir o app após tempo suficiente fora de vista. */
class HomeRetornoAoDiaAtualTest {

    private val hoje = LocalDate.of(2026, 11, 13)
    private val ontem = hoje.minusDays(1)
    private val limite = HomeRetornoAoDiaAtual.LIMITE_SEGUNDO_PLANO_MS

    @Test
    fun `reseta quando estava em outro dia e passou do limite fora de vista`() {
        assertTrue(HomeRetornoAoDiaAtual.deveVoltarParaHoje(ontem, hoje, 0L, limite))
    }

    @Test
    fun `nao reseta em saida curta como camera ou seletor de arquivos`() {
        assertFalse(HomeRetornoAoDiaAtual.deveVoltarParaHoje(ontem, hoje, 0L, limite - 1))
    }

    @Test
    fun `nao reseta sem saida registrada, como inicio a frio ou navegacao interna`() {
        assertFalse(HomeRetornoAoDiaAtual.deveVoltarParaHoje(ontem, hoje, null, limite * 10))
    }

    @Test
    fun `nao reseta quando ja esta em hoje`() {
        assertFalse(HomeRetornoAoDiaAtual.deveVoltarParaHoje(hoje, hoje, 0L, limite * 10))
    }

    @Test
    fun `reseta de dia futuro tambem`() {
        assertTrue(HomeRetornoAoDiaAtual.deveVoltarParaHoje(hoje.plusDays(3), hoje, 0L, limite))
    }

    @Test
    fun `marcador entrega a saida uma unica vez`() {
        HomeMarcadorSegundoPlano.registrarSaida(42L)
        assertEquals(42L, HomeMarcadorSegundoPlano.consumirSaida())
        assertNull(HomeMarcadorSegundoPlano.consumirSaida())
    }

    @Test
    fun `selecao explicita depois da saida nao e desfeita pela marca antiga`() {
        // Deep link/toque no Histórico escolheu o dia em 500 ms, depois da saída em 0 ms.
        assertFalse(HomeRetornoAoDiaAtual.deveVoltarParaHoje(ontem, hoje, 0L, limite * 2, ultimaSelecaoMs = 500L))
    }

    @Test
    fun `selecao anterior a saida nao impede o reset`() {
        assertTrue(HomeRetornoAoDiaAtual.deveVoltarParaHoje(ontem, hoje, 1_000L, limite + 1_000L, ultimaSelecaoMs = 500L))
    }
}
