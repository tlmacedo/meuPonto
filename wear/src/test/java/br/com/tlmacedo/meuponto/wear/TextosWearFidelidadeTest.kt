package br.com.tlmacedo.meuponto.wear

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade do texto do relógio que saiu do código (C-88, PR 31b): igual, caractere a caractere, ao literal que
 * estava em `MainActivity.aplicarStatus`. A tela redonda tem pasta de recursos própria (`values-round`), por isso
 * as duas são conferidas.
 */
@RunWith(RobolectricTestRunner::class)
class TextosWearFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    @Config(sdk = [34], qualifiers = "pt-rBR-round")
    fun `aviso de completar o registro no relogio redondo`() = conferir()

    @Test
    @Config(sdk = [34], qualifiers = "pt-rBR-notround")
    fun `aviso de completar o registro no relogio quadrado`() = conferir()

    private fun conferir() =
        assertEquals("Complete o registro pelo celular", context.getString(R.string.complete_registro_no_celular))
}
