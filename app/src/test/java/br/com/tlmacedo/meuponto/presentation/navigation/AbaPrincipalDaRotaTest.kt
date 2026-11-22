package br.com.tlmacedo.meuponto.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Regra de quando a barra inferior das 3 abas aparece (só nas telas-raiz de cada aba). */
class AbaPrincipalDaRotaTest {

    @Test
    fun `rotas raiz com argumentos pertencem a sua aba`() {
        assertEquals(MeuPontoDestinations.HOME_BASE, abaPrincipalDaRota(MeuPontoDestinations.HOME))
        assertEquals(MeuPontoDestinations.HISTORY_BASE, abaPrincipalDaRota(MeuPontoDestinations.HISTORY))
        assertEquals(MeuPontoDestinations.SETTINGS, abaPrincipalDaRota(MeuPontoDestinations.SETTINGS))
    }

    @Test
    fun `rotas base exatas tambem valem`() {
        assertEquals("home", abaPrincipalDaRota("home"))
        assertEquals("history", abaPrincipalDaRota("history"))
    }

    @Test
    fun `telas de detalhe e rota nula nao mostram a barra`() {
        assertNull(abaPrincipalDaRota(null))
        assertNull(abaPrincipalDaRota(MeuPontoDestinations.BACKUP))
        assertNull(abaPrincipalDaRota(MeuPontoDestinations.HISTORICO_CICLOS))
        // Prefixo parecido não é a aba: "settings" não cobre rotas que apenas começam com o mesmo texto.
        assertNull(abaPrincipalDaRota("settingsX"))
    }
}
