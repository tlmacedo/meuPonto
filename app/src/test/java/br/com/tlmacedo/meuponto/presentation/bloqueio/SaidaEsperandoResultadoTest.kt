package br.com.tlmacedo.meuponto.presentation.bloqueio

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A marca de saída do login da nuvem só existe se o navegador abriu (C-100). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SaidaEsperandoResultadoTest {

    private val app: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `navegador aberto marca a saida`() {
        var marcas = 0
        val aberturas = mutableListOf<Intent>()
        val contexto = object : ContextWrapper(app) {
            override fun startActivity(intent: Intent, options: Bundle?) {
                aberturas += intent
            }
        }

        abrirLoginDaNuvem(contexto, "https://exemplo.test/login") { marcas++ }

        assertThat(aberturas).hasSize(1)
        assertThat(marcas).isEqualTo(1)
    }

    @Test
    fun `falha ao abrir o navegador nao deixa marca`() {
        var marcas = 0
        val contexto = object : ContextWrapper(app) {
            override fun startActivity(intent: Intent, options: Bundle?): Unit =
                throw ActivityNotFoundException("sem navegador")
        }

        assertThrows(ActivityNotFoundException::class.java) {
            abrirLoginDaNuvem(contexto, "https://exemplo.test/login") { marcas++ }
        }

        assertThat(marcas).isEqualTo(0)
    }
}
