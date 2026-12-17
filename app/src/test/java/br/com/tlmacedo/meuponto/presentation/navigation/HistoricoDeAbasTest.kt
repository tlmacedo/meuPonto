package br.com.tlmacedo.meuponto.presentation.navigation

import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations.HISTORY_BASE as HISTORICO
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations.HOME_BASE as INICIO
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations.SETTINGS as CONFIG
import org.junit.Assert.assertEquals
import org.junit.Test

/** C-77: o voltar na raiz de uma aba leva à aba anterior; sem anterior, à Início. */
class HistoricoDeAbasTest {

    @Test
    fun `sem aba anterior volta para a Inicio`() {
        assertEquals(INICIO, HistoricoDeAbas().anterior())
    }

    @Test
    fun `volta na ordem em que as abas foram visitadas`() {
        val h = HistoricoDeAbas().trocar(INICIO, HISTORICO).trocar(HISTORICO, CONFIG)
        assertEquals(HISTORICO, h.anterior())
        assertEquals(INICIO, h.aposVoltar().anterior())
    }

    @Test
    fun `ir e voltar entre duas abas nao cria ciclo`() {
        val h = HistoricoDeAbas()
            .trocar(INICIO, HISTORICO).trocar(HISTORICO, CONFIG).trocar(CONFIG, HISTORICO)
        assertEquals(CONFIG, h.anterior())
        assertEquals(INICIO, h.aposVoltar().anterior())
    }

    @Test
    fun `chegar na Inicio zera o historico`() {
        val h = HistoricoDeAbas().trocar(HISTORICO, CONFIG).trocar(CONFIG, INICIO)
        assertEquals(HistoricoDeAbas(), h)
    }

    @Test
    fun `dia aberto pelo Historico conta como Historico`() {
        assertEquals(HISTORICO, abaDeOrigem(INICIO, HISTORICO))
        assertEquals(INICIO, abaDeOrigem(INICIO, null))
        assertEquals(CONFIG, abaDeOrigem(CONFIG, HISTORICO))
    }

    @Test
    fun `voltar a aba de onde o dia foi aberto nao guarda ela mesma`() {
        assertEquals(HistoricoDeAbas(), HistoricoDeAbas().trocar(HISTORICO, HISTORICO))
    }
}
