package br.com.tlmacedo.meuponto.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

/** C-63: o que o toque num item da barra inferior faz, conforme a aba aberta. */
class ToqueNaBarraTest {

    private val inicio = MeuPontoDestinations.HOME_BASE
    private val historico = MeuPontoDestinations.HISTORY_BASE

    @Test
    fun `de outra aba, Inicio volta para a Home sem mudar o dia`() {
        assertEquals(ToqueNaBarra.TROCAR_DE_ABA, toqueNaBarra(abaAtual = historico, destino = inicio))
    }

    @Test
    fun `ja na Home, Inicio vai para hoje`() {
        assertEquals(ToqueNaBarra.IR_PARA_HOJE, toqueNaBarra(abaAtual = inicio, destino = inicio))
    }

    @Test
    fun `tocar na propria aba fora da Home nao faz nada`() {
        assertEquals(ToqueNaBarra.NADA, toqueNaBarra(abaAtual = historico, destino = historico))
    }
}
