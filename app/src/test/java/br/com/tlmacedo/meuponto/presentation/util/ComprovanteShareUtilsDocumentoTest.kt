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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComprovanteShareUtilsDocumentoTest {

    private val context: Application = ApplicationProvider.getApplicationContext()

    /** O FileProvider guarda as raízes em cache estático; cada teste Robolectric tem uma pasta nova. */
    @Before
    fun limparCacheDoFileProvider() {
        val campo = FileProvider::class.java.getDeclaredField("sCache")
        campo.isAccessible = true
        (campo.get(null) as MutableMap<*, *>).clear()
    }

    private fun arquivo(nome: String): File {
        val pasta = File(context.filesDir, "comprovantes/ausencias/documentos_ferias").apply { mkdirs() }
        return File(pasta, nome).apply { writeBytes(byteArrayOf(1, 2, 3)) }
    }

    @Test
    fun `intent de documento PDF usa ACTION_SEND com MIME do PDF`() {
        val intent = criarIntentCompartilhamentoDocumento(
            context, arquivo("aviso.pdf"), "application/pdf", "Aviso de férias"
        )
        assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(intent.type).isEqualTo("application/pdf")
        assertThat(intent.getStringExtra(Intent.EXTRA_SUBJECT)).isEqualTo("Aviso de férias")
    }

    @Test
    fun `intent de documento leva URI do FileProvider e permissao de leitura`() {
        val intent = criarIntentCompartilhamentoDocumento(
            context, arquivo("recibo.jpg"), "image/jpeg", "Recibo"
        )
        @Suppress("DEPRECATION")
        val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertThat(uri).isNotNull()
        assertThat(uri!!.scheme).isEqualTo("content")
        assertThat(uri.toString()).contains("fileprovider")
        assertThat(intent.type).isEqualTo("image/jpeg")
        assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .isEqualTo(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    @Test
    fun `intent de abrir no leitor usa ACTION_VIEW com MIME e permissao de leitura`() {
        val intent = criarIntentAbrirDocumento(context, arquivo("aviso2.pdf"), "application/pdf")
        assertThat(intent.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(intent.type).isEqualTo("application/pdf")
        assertThat(intent.data.toString()).contains("fileprovider")
        assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .isEqualTo(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
