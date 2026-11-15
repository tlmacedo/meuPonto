package br.com.tlmacedo.meuponto.presentation.util

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Intent de "Compartilhar o dia": texto sozinho, texto + 1 foto ou texto + várias fotos. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComprovanteShareUtilsDiaTest {

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val texto = "Ponto de 10/11/2026 (terça)\nTrabalhado: 04h 32min"

    /** O FileProvider guarda as raízes em cache estático; cada teste Robolectric tem uma pasta nova. */
    @Before
    fun limparCacheDoFileProvider() {
        val campo = FileProvider::class.java.getDeclaredField("sCache")
        campo.isAccessible = true
        (campo.get(null) as MutableMap<*, *>).clear()
    }

    private fun foto(nome: String): File {
        val pasta = File(context.filesDir, "comprovantes").apply { mkdirs() }
        return File(pasta, nome).apply { writeBytes(byteArrayOf(1, 2, 3)) }
    }

    @Test
    fun `sem fotos envia so o texto com ACTION_SEND`() {
        val intent = criarIntentCompartilhamentoDia(context, texto, emptyList())
        assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(intent.type).isEqualTo("text/plain")
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).isEqualTo(texto)
        assertThat(intent.hasExtra(Intent.EXTRA_STREAM)).isFalse()
    }

    @Test
    fun `com uma foto envia a imagem com o texto como legenda`() {
        val intent = criarIntentCompartilhamentoDia(context, texto, listOf(foto("a.jpg")))
        assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(intent.type).isEqualTo("image/*")
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).isEqualTo(texto)
        @Suppress("DEPRECATION")
        val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertThat(uri).isNotNull()
        assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .isEqualTo(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    @Test
    fun `com varias fotos usa ACTION_SEND_MULTIPLE com todas as imagens e o texto`() {
        val intent = criarIntentCompartilhamentoDia(
            context, texto, listOf(foto("a.jpg"), foto("b.jpg"), foto("c.jpg"))
        )
        assertThat(intent.action).isEqualTo(Intent.ACTION_SEND_MULTIPLE)
        assertThat(intent.type).isEqualTo("image/*")
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).isEqualTo(texto)
        @Suppress("DEPRECATION")
        val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
        assertThat(uris).hasSize(3)
    }

    @Test
    fun `nunca expoe caminho interno so URI content do FileProvider`() {
        val intent = criarIntentCompartilhamentoDia(context, texto, listOf(foto("a.jpg"), foto("b.jpg")))
        @Suppress("DEPRECATION")
        val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)!!
        uris.forEach { uri ->
            assertThat(uri.scheme).isEqualTo("content")
            assertThat(uri.toString()).contains("fileprovider")
        }
    }
}
