package br.com.tlmacedo.meuponto.util.logging

import android.util.Log
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

class AppFileLoggingTreeTest {

    @Test
    fun `log deve escrever mensagem sanitizada no arquivo do app`() {
        val dir = createTempDir(prefix = "app-log-test")
        val tree = AppFileLoggingTree(logDir = dir)

        tree.write(
            priority = Log.INFO,
            tag = "Teste",
            message = "Falha com tokenSync=abc123 em content://arquivo",
            t = null
        )

        val texto = File(dir, "app.log").readText()
        assertThat(texto).contains("I/Teste")
        assertThat(texto).contains("tokenSync=<redacted>")
        assertThat(texto).contains("<uri-redacted>")
        assertThat(texto).doesNotContain("abc123")
        assertThat(texto).doesNotContain("content://arquivo")
    }

    @Test
    fun `log deve rotacionar quando arquivo passa do limite`() {
        val dir = createTempDir(prefix = "app-log-rotate-test")
        File(dir, "app.log").writeText("x".repeat(32))
        val tree = AppFileLoggingTree(logDir = dir, maxFileBytes = 10, maxRotatedFiles = 2)

        tree.write(Log.INFO, "Teste", "nova linha", null)

        assertThat(File(dir, "app-1.log").exists()).isTrue()
        assertThat(File(dir, "app.log").readText()).contains("nova linha")
    }
}
