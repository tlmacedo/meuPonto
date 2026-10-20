package br.com.tlmacedo.meuponto.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComprovanteImageStorageOrfaosTest {

    private lateinit var context: Context
    private lateinit var raiz: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        raiz = File(context.filesDir, "comprovantes").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        raiz.deleteRecursively()
    }

    private fun criar(relativo: String): File =
        File(raiz, relativo).apply { parentFile?.mkdirs(); writeBytes(byteArrayOf(1)) }

    @Test
    fun `limpeza de orfaos preserva jpg dos documentos das ferias e apaga jpg solto`() = runTest {
        val doc = criar("ausencias/documentos_ferias/emprego_1/ausencia_2/doc_20261018_101010123.jpg")
        val solto = criar("emprego_1/2026/10/solto.jpg")
        val soltoAusencia = criar("ausencias/emprego_1/2026/10/ausencia_9_x.jpg")

        val removidos = ComprovanteImageStorage(context).cleanupOrphanImages(emptySet())

        assertThat(doc.exists()).isTrue()
        assertThat(solto.exists()).isFalse()
        assertThat(soltoAusencia.exists()).isFalse()
        assertThat(removidos).isEqualTo(2)
    }
}
