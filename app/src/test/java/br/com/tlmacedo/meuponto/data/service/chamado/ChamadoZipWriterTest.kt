package br.com.tlmacedo.meuponto.data.service.chamado

import br.com.tlmacedo.meuponto.domain.model.chamado.ManifestSaida
import com.google.common.truth.Truth.assertThat
import com.google.gson.Gson
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipFile

class ChamadoZipWriterTest {

    private val gson = Gson()

    private val manifestTeste = ManifestSaida(
        identificador = "CHM-20260523-TEST01",
        sequencia = 1,
        tokenSync = "token_teste_hmac",
        usuarioEmailHash = "hash_email",
        criadoEm = "2026-05-23T10:00:00",
        appVersion = "1.0.0",
        appVersionCode = 1
    )

    @Test
    fun `escrever deve criar zip com manifest relato logs e anexos`() {
        val zipFile = File.createTempFile("chamado_test", ".zip").apply { deleteOnExit() }

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            manifest = manifestTeste,
            relato = "Relato do usuário",
            logs = "Logs do app",
            anexos = listOf(
                ChamadoAnexoZipInput(
                    name = "anexos/1_erro.png",
                    sourceDescription = "erro.png",
                    openStream = { ByteArrayInputStream("imagem".toByteArray()) }
                )
            ),
            gson = gson
        )

        ZipFile(zipFile).use { zip ->
            assertThat(zip.getEntry("manifest.json")).isNotNull()
            assertThat(zip.getEntry("relato.txt")).isNotNull()
            assertThat(zip.getEntry("logs.txt")).isNotNull()
            assertThat(zip.getEntry("anexos/1_erro.png")).isNotNull()
            assertThat(zip.readText("manifest.json")).contains("CHM-20260523-TEST01")
            assertThat(zip.readText("manifest.json")).contains("CHAMADO_USUARIO")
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
            manifest = manifestTeste,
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
            ),
            gson = gson
        )

        ZipFile(zipFile).use { zip ->
            assertThat(zip.getEntry("manifest.json")).isNotNull()
            assertThat(zip.getEntry("relato.txt")).isNotNull()
            assertThat(zip.getEntry("logs.txt")).isNotNull()
            assertThat(zip.getEntry("anexos/1_ok.jpg")).isNotNull()
            assertThat(zip.getEntry("anexos/falhas.txt")).isNotNull()
            assertThat(zip.readText("anexos/falhas.txt")).contains("falha.mp4")
        }
    }

    @Test
    fun `manifest deve conter tokenSync e identificador corretos`() {
        val zipFile = File.createTempFile("chamado_manifest_test", ".zip").apply { deleteOnExit() }
        val manifest = ManifestSaida(
            identificador = "CHM-20260523-SEGURO",
            sequencia = 3,
            tokenSync = "hmac_seguro_especifico",
            usuarioEmailHash = "hash_do_email",
            criadoEm = "2026-05-23T12:00:00",
            appVersion = "2.5.0",
            appVersionCode = 250
        )

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            manifest = manifest,
            relato = "Resposta do usuário",
            logs = "",
            anexos = emptyList(),
            gson = gson
        )

        ZipFile(zipFile).use { zip ->
            val manifestJson = zip.readText("manifest.json")
            assertThat(manifestJson).contains("CHM-20260523-SEGURO")
            assertThat(manifestJson).contains("hmac_seguro_especifico")
            assertThat(manifestJson).contains("3") // sequencia
        }
    }

    private fun ZipFile.readText(entryName: String): String =
        getInputStream(getEntry(entryName)).bufferedReader().use { it.readText() }
}
