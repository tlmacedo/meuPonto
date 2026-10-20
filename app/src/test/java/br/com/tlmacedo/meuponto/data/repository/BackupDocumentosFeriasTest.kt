package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Prova que o backup de imagens/comprovantes leva os documentos das férias (PDF e JPG) em
 * `comprovantes/ausencias/documentos_ferias/…` e que a restauração os religa pelos mesmos
 * caminhos relativos, sem permitir que uma entrada com `..` escape da pasta.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupDocumentosFeriasTest {

    private lateinit var context: Context
    private lateinit var filesDirOriginal: File

    private val pdf = ByteArray(300) { (it * 7).toByte() } + "%PDF-1.4".toByteArray()
    private val jpg = ByteArray(500) { (it * 13).toByte() }

    private fun repo() = BackupRepositoryImpl(
        context = context,
        database = mockk(relaxed = true),
        checkpointManager = mockk(relaxed = true),
        preferencesDataStore = mockk(relaxed = true),
        preferencesRepository = mockk(relaxed = true)
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        filesDirOriginal = context.filesDir
        File(context.filesDir, "comprovantes").deleteRecursively()
    }

    @After
    fun limpar() {
        File(context.filesDir, "comprovantes").deleteRecursively()
        File(context.filesDir.parentFile, "fora.txt").delete()
    }

    private fun docs() = File(context.filesDir, "comprovantes/ausencias/documentos_ferias/emprego_1/ausencia_3")

    @Test
    fun `exporta e restaura PDF e JPG dos documentos das ferias pelos mesmos caminhos`() = runTest {
        docs().mkdirs()
        File(docs(), "aviso.pdf").writeBytes(pdf)
        File(docs(), "recibo.jpg").writeBytes(jpg)

        val zip = ByteArrayOutputStream()
        val exportados = repo().exportarImagens(zip).getOrThrow()
        assertThat(exportados).isEqualTo(2)

        // Aparelho "limpo": nada em comprovantes
        File(context.filesDir, "comprovantes").deleteRecursively()
        assertThat(docs().exists()).isFalse()

        val restaurados = repo().importarImagens(ByteArrayInputStream(zip.toByteArray())).getOrThrow()

        assertThat(restaurados).isEqualTo(2)
        assertThat(File(docs(), "aviso.pdf").readBytes()).isEqualTo(pdf)
        assertThat(File(docs(), "recibo.jpg").readBytes()).isEqualTo(jpg)
    }

    @Test
    fun `entrada de ZIP com pontos-pontos nao escapa da pasta de comprovantes`() = runTest {
        val zip = ByteArrayOutputStream()
        ZipOutputStream(zip).use {
            it.putNextEntry(ZipEntry("comprovantes/../../fora.txt"))
            it.write("malicioso".toByteArray())
            it.closeEntry()
            it.putNextEntry(ZipEntry("comprovantes/ausencias/documentos_ferias/emprego_1/ausencia_3/ok.pdf"))
            it.write(pdf)
            it.closeEntry()
        }

        val restaurados = repo().importarImagens(ByteArrayInputStream(zip.toByteArray())).getOrThrow()

        assertThat(restaurados).isEqualTo(1)
        assertThat(File(context.filesDir.parentFile, "fora.txt").exists()).isFalse()
        assertThat(File(context.filesDir, "fora.txt").exists()).isFalse()
        assertThat(File(docs(), "ok.pdf").readBytes()).isEqualTo(pdf)
    }

    @Test
    fun `limpeza de orfaos nao apaga JPG dos documentos das ferias`() = runTest {
        docs().mkdirs()
        val jpgDoc = File(docs(), "recibo.jpg").apply { writeBytes(jpg) }

        ComprovanteImageStorage(context).cleanupOrphanImages(emptySet())

        assertThat(jpgDoc.exists()).isTrue()
    }
}
