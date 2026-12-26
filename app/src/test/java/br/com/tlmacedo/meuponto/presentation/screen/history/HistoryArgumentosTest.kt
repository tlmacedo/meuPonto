package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Argumento `filtro` da rota e textos fixos de erro (review do PR #100, item F). */
class HistoryArgumentosTest {

    @Test
    fun `filtro invalido continua sendo ignorado`() {
        assertNull(interpretarArgumentoFiltro("NAO_EXISTE"))
    }

    @Test
    fun `filtro valido e interpretado`() {
        assertEquals(ArgumentoFiltroHistory.Filtro(FiltroHistorico.FERIAS), interpretarArgumentoFiltro("FERIAS"))
    }

    @Test
    fun `mensagem de erro de carga nao promete que os registros estao salvos`() {
        val texto = mensagemDeErroDeCarga(recursosHistorico, IllegalStateException("x"))
        assertEquals("Não foi possível carregar o histórico. Tente novamente; se continuar, reinicie o app.", texto)
    }
}
