package br.com.tlmacedo.meuponto.util.foto

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/** Provedor de teste: serve arquivos do diretório de cache informando o MIME desejado. */
class ProvedorDocumentoTeste : ContentProvider() {
    override fun onCreate() = true
    override fun getType(uri: Uri): String? = tipos[uri.lastPathSegment]
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        ParcelFileDescriptor.open(
            arquivos[uri.lastPathSegment] ?: throw FileNotFoundException(),
            ParcelFileDescriptor.MODE_READ_ONLY
        )

    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0

    companion object {
        val tipos = mutableMapOf<String, String?>()
        val arquivos = mutableMapOf<String, File>()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DocumentoFeriasStorageTest {

    private lateinit var context: Context
    private lateinit var storage: DocumentoFeriasStorage
    private val leitorPdf = mockk<LeitorPdf>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        every { leitorPdf.contarPaginas(any()) } returns 1
        Robolectric.setupContentProvider(ProvedorDocumentoTeste::class.java, AUTORIDADE)
        ProvedorDocumentoTeste.tipos.clear()
        ProvedorDocumentoTeste.arquivos.clear()
        storage = DocumentoFeriasStorage(
            context,
            ImageCompressor(),
            ImageResizer(context),
            ImageHashCalculator(context),
            leitorPdf
        )
    }

    @After
    fun tearDown() {
        File(context.filesDir, "comprovantes").deleteRecursively()
    }

    private fun uriDe(nome: String, bytes: ByteArray, mime: String?): Uri {
        val arquivo = File(context.cacheDir, nome).apply { writeBytes(bytes) }
        ProvedorDocumentoTeste.arquivos[nome] = arquivo
        ProvedorDocumentoTeste.tipos[nome] = mime
        return Uri.parse("content://$AUTORIDADE/$nome")
    }

    private fun jpegBytes(largura: Int = 40, altura: Int = 30): ByteArray {
        val bmp = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888)
        return ByteArrayOutputStream().also {
            bmp.compress(Bitmap.CompressFormat.JPEG, 100, it)
        }.toByteArray()
    }

    private fun pdfBytes(extra: Int = 0): ByteArray =
        ("%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF\n").toByteArray() + ByteArray(extra)

    private fun arquivosGravados(): List<File> =
        File(context.filesDir, "comprovantes").walkTopDown().filter { it.isFile }.toList()

    @Test
    fun `imagem JPEG vira JPEG recomprimido no caminho esperado`() = runTest {
        val uri = uriDe("a.jpg", jpegBytes(), "image/jpeg")

        val r = storage.salvar(uri, empregoId = 3, ausenciaId = 9)

        assertThat(r).isInstanceOf(ResultadoArmazenamento.Salvo::class.java)
        val salvo = r as ResultadoArmazenamento.Salvo
        assertThat(salvo.relativePath)
            .matches("ausencias/documentos_ferias/emprego_3/ausencia_9/doc_\\d{8}_\\d{9}\\.jpg")
        assertThat(salvo.mimeType).isEqualTo("image/jpeg")
        assertThat(salvo.hash).isNotNull()
        val arq = storage.arquivo(salvo.relativePath)
        assertThat(arq.exists()).isTrue()
        assertThat(arq.length()).isEqualTo(salvo.tamanhoBytes)
        assertThat(arquivosGravados()).hasSize(1)
    }

    @Test
    fun `PDF valido e copiado byte a byte`() = runTest {
        val bytes = pdfBytes()
        val uri = uriDe("a.pdf", bytes, "application/pdf")

        val r = storage.salvar(uri, 3, 9) as ResultadoArmazenamento.Salvo

        assertThat(r.relativePath).endsWith(".pdf")
        assertThat(r.mimeType).isEqualTo("application/pdf")
        assertThat(storage.arquivo(r.relativePath).readBytes()).isEqualTo(bytes)
        assertThat(r.tamanhoBytes).isEqualTo(bytes.size.toLong())
        assertThat(arquivosGravados()).hasSize(1)
    }

    @Test
    fun `PDF que nao abre ou sem paginas devolve Erro sem arquivo`() = runTest {
        every { leitorPdf.contarPaginas(any()) } returns 0
        val uri = uriDe("zero.pdf", pdfBytes(), "application/pdf")

        val r = storage.salvar(uri, 3, 9)

        assertThat(r).isInstanceOf(ResultadoArmazenamento.Erro::class.java)
        assertThat((r as ResultadoArmazenamento.Erro).mensagem).contains("PDF")
        assertThat(arquivosGravados()).isEmpty()
    }

    @Test
    fun `PDF acima do limite e recusado sem deixar arquivo`() = runTest {
        val uri = uriDe(
            "grande.pdf",
            pdfBytes(extra = (DocumentoFeriasStorage.LIMITE_PDF_BYTES).toInt()),
            "application/pdf"
        )

        val r = storage.salvar(uri, 3, 9)

        assertThat(r).isInstanceOf(ResultadoArmazenamento.Recusado::class.java)
        assertThat((r as ResultadoArmazenamento.Recusado).mensagem).contains("25 MB")
        assertThat(arquivosGravados()).isEmpty()
    }

    @Test
    fun `texto e recusado com mensagem do tipo`() = runTest {
        val uri = uriDe("a.txt", "olá".toByteArray(), "text/plain")

        val r = storage.salvar(uri, 3, 9)

        assertThat(r).isInstanceOf(ResultadoArmazenamento.Recusado::class.java)
        assertThat((r as ResultadoArmazenamento.Recusado).mensagem).contains("imagem ou PDF")
        assertThat(arquivosGravados()).isEmpty()
    }

    @Test
    fun `zip sem tipo informado e recusado pelo conteudo`() = runTest {
        val uri = uriDe("a.zip", byteArrayOf(0x50, 0x4B, 3, 4, 0, 0, 0, 0), null)

        val r = storage.salvar(uri, 3, 9)

        assertThat(r).isInstanceOf(ResultadoArmazenamento.Recusado::class.java)
        assertThat(arquivosGravados()).isEmpty()
    }

    @Test
    fun `imagem corrompida devolve Erro sem arquivo`() = runTest {
        // O decodificador do Robolectric aceita qualquer bytes; no aparelho o BitmapFactory
        // devolve null para imagem corrompida, o que simulamos pelo ImageResizer.
        val resizer = mockk<ImageResizer>()
        every { resizer.loadAndResize(any<File>(), any()) } returns null
        val storageRuim = DocumentoFeriasStorage(
            context, ImageCompressor(), resizer, ImageHashCalculator(context), leitorPdf
        )
        val uri = uriDe("ruim.jpg", byteArrayOf(1, 2, 3, 4, 5, 6), "image/jpeg")

        val r = storageRuim.salvar(uri, 3, 9)

        assertThat(r).isInstanceOf(ResultadoArmazenamento.Erro::class.java)
        assertThat(arquivosGravados()).isEmpty()
    }

    @Test
    fun `uri que falha no meio devolve Erro e nao deixa arquivo parcial`() = runTest {
        val uri = Uri.parse("content://outra.autoridade/quebra")
        shadowOf(context.contentResolver).registerInputStream(uri, object : InputStream() {
            private var n = 0
            override fun read(): Int {
                if (n++ > 100) throw FileNotFoundException("sumiu")
                return 0x25
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (n > 0) throw FileNotFoundException("sumiu")
                n = 1
                b[off] = 0x25
                return 1
            }
        })

        val r = storage.salvar(uri, 3, 9)

        assertThat(r).isInstanceOf(ResultadoArmazenamento.Erro::class.java)
        assertThat(arquivosGravados()).isEmpty()
    }

    @Test
    fun `remover apaga e devolve false se nao existe`() = runTest {
        val uri = uriDe("a.pdf", pdfBytes(), "application/pdf")
        val salvo = storage.salvar(uri, 3, 9) as ResultadoArmazenamento.Salvo

        assertThat(storage.remover(salvo.relativePath)).isTrue()
        assertThat(storage.arquivo(salvo.relativePath).exists()).isFalse()
        assertThat(storage.remover(salvo.relativePath)).isFalse()
    }

    @Test
    fun `remover e arquivo recusam caminho fora de comprovantes`() = runTest {
        assertThat(storage.remover("../x.pdf")).isFalse()
    }

    private companion object {
        const val AUTORIDADE = "br.com.tlmacedo.meuponto.teste.documentos"
    }
}
