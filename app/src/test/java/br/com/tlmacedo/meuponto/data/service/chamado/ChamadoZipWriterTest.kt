package br.com.tlmacedo.meuponto.data.service.chamado

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipFile

class ChamadoZipWriterTest {

    @Test
    fun `escrever deve criar zip com relato logs e anexos`() {
        val zipFile = File.createTempFile("chamado_test", ".zip").apply { deleteOnExit() }

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            relato = "Relato do usuário",
            logs = "Logs do app",
            anexos = listOf(
                ChamadoAnexoZipInput(
                    name = "anexos/1_erro.png",
                    sourceDescription = "erro.png",
                    openStream = { ByteArrayInputStream("imagem".toByteArray()) }
                )
            )
        )

        ZipFile(zipFile).use { zip ->
            assertThat(zip.getEntry("relato.txt")).isNotNull()
            assertThat(zip.getEntry("logs.txt")).isNotNull()
            assertThat(zip.getEntry("anexos/1_erro.png")).isNotNull()
            assertThat(zip.readText("relato.txt")).contains("Relato do usuário")
            assertThat(zip.readText("logs.txt")).contains("Logs do app")
            assertThat(zip.readText("anexos/1_erro.png")).contains("imagem")
        }
    }

    @Test
    fun `escrever deve manter zip valido quando um anexo falhar`() {
        val zipFile = File.createTempFile("chamado_test_falha", ".zip").apply { deleteOnExit() }

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            relato = "Relato",
            logs = "Logs",
            anexos = listOf(
                ChamadoAnexoZipInput(
                    name = "anexos/1_ok.jpg",
                    sourceDescription = "ok.jpg",
                    openStream = { ByteArrayInputStream("ok".toByteArray()) }
                ),
                ChamadoAnexoZipInput(
                    name = "anexos/2_falha.mp4",
                    sourceDescription = "falha.mp4",
                    openStream = { null }
                )
            )
        )

        ZipFile(zipFile).use { zip ->
            assertThat(zip.getEntry("relato.txt")).isNotNull()
            assertThat(zip.getEntry("logs.txt")).isNotNull()
            assertThat(zip.getEntry("anexos/1_ok.jpg")).isNotNull()
            assertThat(zip.getEntry("anexos/falhas.txt")).isNotNull()
            assertThat(zip.readText("anexos/falhas.txt")).contains("falha.mp4")
        }
    }

    private fun ZipFile.readText(entryName: String): String =
        getInputStream(getEntry(entryName)).bufferedReader().use { it.readText() }
}
