package br.com.tlmacedo.meuponto.presentation.screen.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeDiaSemRegistroTest {

    @Test
    fun `hoje com registro liberado orienta o proximo passo`() {
        val t = textosDiaSemRegistro(recursos, isHoje = true, podeRegistrarPonto = true)
        assertEquals("Nenhum registro hoje.", t.titulo)
        assertEquals("Toque em Registrar entrada para começar.", t.orientacao)
    }

    @Test
    fun `hoje sem permissao de registrar so constata o vazio`() {
        val t = textosDiaSemRegistro(recursos, isHoje = true, podeRegistrarPonto = false)
        assertEquals("Nenhum registro hoje.", t.titulo)
        assertNull(t.orientacao)
    }

    @Test
    fun `outros dias usam a frase neutra`() {
        val t = textosDiaSemRegistro(recursos, isHoje = false, podeRegistrarPonto = true)
        assertEquals("Nenhum registro neste dia.", t.titulo)
        assertNull(t.orientacao)
    }

    @Test
    fun `atalho de ausencia so aparece em dia util que aceita registro`() {
        fun atalho(pode: Boolean = true, folga: Boolean = false, descanso: Boolean = false, semJornada: Boolean = false) =
            mostrarAtalhoAusencia(pode, folga, descanso, semJornada)

        assertTrue(atalho())
        assertFalse(atalho(pode = false))
        assertFalse(atalho(folga = true))
        assertFalse(atalho(descanso = true))
        // Folga semanal (domingo): jornada prevista zero, só a frase.
        assertFalse(atalho(semJornada = true))
    }
}
