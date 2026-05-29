package br.com.tlmacedo.meuponto.util.logging

import android.content.Context
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.Test
import java.io.File

class AppLogCollectorTest {

    @Test
    fun `collect deve retornar fallback quando nao ha logs`() {
        val collector = AppLogCollector(contextWithFilesDir(createTempDir(prefix = "empty-logs")))

        assertThat(collector.collect()).isEqualTo("Nenhum log do aplicativo disponível.")
    }

    @Test
    fun `collect deve juntar logs rotacionados e limitar tamanho`() {
        val filesDir = createTempDir(prefix = "logs")
        val logsDir = File(filesDir, "logs").apply { mkdirs() }
        File(logsDir, "app-1.log").writeText("linha antiga\n")
        File(logsDir, "app.log").writeText("linha atual\n")
        val collector = AppLogCollector(contextWithFilesDir(filesDir))

        val logs = collector.collect(maxChars = 20)

        assertThat(logs).contains("linha atual")
        assertThat(logs.length).isAtMost(20)
    }

    private fun contextWithFilesDir(filesDir: File): Context =
        mockk {
            every { this@mockk.filesDir } returns filesDir
        }
}
