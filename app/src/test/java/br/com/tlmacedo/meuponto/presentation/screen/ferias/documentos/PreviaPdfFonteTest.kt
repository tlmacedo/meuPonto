package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreviaPdfFonteTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FonteQueFecha(private val fechou: CountDownLatch, val fechamentos: AtomicInteger) :
        FontePaginasPdf<Bitmap> {
        override val quantidade = 1
        override fun renderizar(indice: Int, larguraPx: Int): Bitmap =
            Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)

        override fun close() {
            fechamentos.incrementAndGet()
            fechou.countDown()
        }
    }

    @Test
    fun `fechar a previa enquanto o PDF ainda abre fecha a fonte depois que ela fica pronta`() {
        val fechou = CountDownLatch(1)
        val fechamentos = AtomicInteger(0)
        val liberar = CompletableDeferred<Unit>()
        val iniciou = CountDownLatch(1)
        val visivel = mutableStateOf(true)

        composeRule.setContent {
            if (visivel.value) {
                DocumentoPdfPreview(
                    titulo = "Aviso", subtitulo = null, arquivo = File("x.pdf"),
                    aoCompartilhar = {}, aoAbrirNoLeitor = {}, aoFechar = {},
                    abrirFonte = {
                        iniciou.countDown()
                        // Abertura lenta: simula o PdfRenderer demorando.
                        kotlinx.coroutines.runBlocking { liberar.await() }
                        FonteQueFecha(fechou, fechamentos)
                    }
                )
            }
        }
        assertThat(iniciou.await(5, TimeUnit.SECONDS)).isTrue()

        // A prévia sai da composição antes de a abertura terminar.
        composeRule.runOnIdle { visivel.value = false }
        // Garante que a prévia JÁ saiu da composição (efeito cancelado) antes de liberar a abertura.
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Aviso").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()
        // Ainda nada foi fechado: a abertura só termina agora, já com o efeito cancelado.
        assertThat(fechamentos.get()).isEqualTo(0)
        liberar.complete(Unit)

        // O retorno da abertura volta pela thread principal, que só roda quando o teste a "bombeia".
        val limite = System.currentTimeMillis() + 5_000
        while (fechou.count > 0 && System.currentTimeMillis() < limite) {
            composeRule.waitForIdle()
            Thread.sleep(20)
        }
        assertThat(fechou.count).isEqualTo(0)
        assertThat(fechamentos.get()).isEqualTo(1)
    }
}
