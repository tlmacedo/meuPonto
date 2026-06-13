package br.com.tlmacedo.meuponto.data.service.chamado

import br.com.tlmacedo.meuponto.domain.model.chamado.AndroidRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.AppRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoEnvelopeV2
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoPacoteAppInfo
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoPacotePayload
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.DispositivoRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoEventoV2
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoExportacaoV2
import br.com.tlmacedo.meuponto.domain.model.chamado.ManifestSaida
import br.com.tlmacedo.meuponto.domain.model.chamado.RelatoSaida
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaUsuarioExportacaoV2
import br.com.tlmacedo.meuponto.domain.model.chamado.SistemaRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_CHAMADO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_CHAMADO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.UsuarioRelato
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

    private val envelopeTeste = ChamadoEnvelopeV2(
        tipoPacote = TIPO_PACOTE_CHAMADO_USUARIO,
        chamadoId = "CHM-20260523-TEST01",
        titulo = "Erro ao registrar ponto",
        slug = "erro_ao_registrar_ponto",
        packageRevision = 1,
        geradoEm = "2026-05-23T10:00:00",
        origem = "APP_MOBILE",
        destino = "APP_DESKTOP",
        app = ChamadoPacoteAppInfo(
            nome = "Meu Ponto",
            packageName = "br.com.tlmacedo.meuponto",
            versaoOrigem = "1.0.0",
            codigoVersaoOrigem = 1
        ),
        payload = ChamadoPacotePayload(
            arquivoPrincipal = "relato.json",
            historico = "historico.json"
        )
    )

    private val historicoTeste = HistoricoExportacaoV2(
        chamadoId = "CHM-20260523-TEST01",
        eventos = listOf(
            HistoricoEventoV2(
                id = 1,
                criadoEm = "2026-05-23T10:00:00",
                autor = "João da Silva",
                mensagem = "CHAMADO_CRIADO: chamado aberto pelo usuário.",
                statusAnterior = null,
                statusNovo = "ABERTO"
            )
        )
    )

    private val relatoTeste = RelatoSaida(
        chamado = ChamadoRelato(
            identificador = "CHM-20260523-TEST01",
            tipo = TIPO_CHAMADO_USUARIO,
            tipoLabel = "Abertura",
            sequencia = 1,
            criadoEm = "2026-05-23T10:00:00",
            titulo = "Erro ao registrar ponto",
            categoria = "BUG",
            categoriaLabel = "Erro / Bug",
            prioridade = "ALTA",
            prioridadeLabel = "Alta",
            descricao = "O app trava ao tentar registrar o ponto de entrada.",
            passosParaReproduzir = "1. Abrir app\n2. Tocar em Registrar Entrada",
            empregoId = 42L
        ),
        usuario = UsuarioRelato(
            nome = "João da Silva",
            email = "joao@exemplo.com"
        ),
        app = AppRelato(
            versao = "1.0.0",
            codigoVersao = 1,
            buildType = "debug",
            applicationId = "br.com.tlmacedo.meuponto",
            instaladoEm = "2026-05-01T10:00:00Z",
            atualizadoEm = "2026-05-20T10:00:00Z"
        ),
        dispositivo = DispositivoRelato(
            fabricante = "Google",
            modelo = "Pixel 7",
            produto = "panther",
            marca = "google",
            hardware = "lynx",
            placa = "lynx",
            fingerprint = "google/panther/panther:13/TQ3A.230605.012/10161073:user/release-keys",
            arquiteturasSuportadas = listOf("arm64-v8a", "armeabi-v7a", "armeabi"),
            device = "panther",
            bootloader = "cloudripper",
            display = "TQ3A.230605.012",
            serial = "RXGL20862QW"
        ),
        android = AndroidRelato(
            versao = "13",
            nivelApi = 33,
            codinome = "REL",
            patchSeguranca = "2026-05-05",
            buildId = "TQ3A.230605.012",
            incremental = "10161073"
        ),
        sistema = SistemaRelato(
            locale = "pt-BR",
            idioma = "português",
            pais = "Brasil",
            fusoHorario = "America/Sao_Paulo",
            larguraTela = 1080,
            alturaTela = 2400,
            densidadeTela = 2.625f,
            memoriaDisponivelMb = 1024L,
            memoriaTotalMb = 8192L,
            armazenamentoDisponivelMb = 30720L,
            redeConectada = true,
            tipoRede = "wifi",
            nivelBateria = 87,
            bateriaCargando = false,
            modoEconomiaEnergia = false,
            notificacoesHabilitadas = true,
            alarmeExatoDisponivel = true,
            permissoes = mapOf("CAMERA" to true, "ACCESS_FINE_LOCATION" to false)
        )
    )

    @Test
    fun `escrever deve criar zip com manifest relato json logs e anexos`() {
        val zipFile = File.createTempFile("chamado_test", ".zip").apply { deleteOnExit() }

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            envelope = envelopeTeste,
            manifest = manifestTeste,
            relato = relatoTeste,
            historico = historicoTeste,
            respostaUsuario = null,
            chamadoMd = "Resumo",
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
            assertThat(zip.getEntry("chamado.json")).isNotNull()
            assertThat(zip.getEntry("historico.json")).isNotNull()
            assertThat(zip.getEntry("app/logs.txt")).isNotNull()
            assertThat(zip.getEntry("manifest.json")).isNotNull()
            assertThat(zip.getEntry("relato.json")).isNotNull()
            assertThat(zip.getEntry("relato.txt")).isNull()           // txt foi removido
            assertThat(zip.getEntry("logs.txt")).isNotNull()
            assertThat(zip.getEntry("anexos/1_erro.png")).isNotNull()

            // manifest.json — integridade do protocolo de sync
            assertThat(zip.readText("manifest.json")).contains("CHM-20260523-TEST01")
            assertThat(zip.readText("manifest.json")).contains("CHAMADO_USUARIO")
            assertThat(zip.readText("chamado.json")).contains("\"tipoPacote\":\"CHAMADO_USUARIO\"")
            assertThat(zip.readText("historico.json")).contains("CHAMADO_CRIADO")

            // relato.json — conteúdo digitado pelo usuário
            val relatoJson = zip.readText("relato.json")
            assertThat(relatoJson).contains("CHM-20260523-TEST01")
            assertThat(relatoJson).contains("Erro ao registrar ponto")
            assertThat(relatoJson).contains("O app trava ao tentar registrar o ponto de entrada")
            assertThat(relatoJson).contains("joao@exemplo.com")

            // relato.json — informações automáticas do dispositivo
            assertThat(relatoJson).contains("Pixel 7")
            assertThat(relatoJson).contains("RXGL20862QW")
            assertThat(relatoJson).contains("TQ3A.230605.012")
            assertThat(relatoJson).contains("arm64-v8a")
            assertThat(relatoJson).contains("pt-BR")
            assertThat(relatoJson).contains("America/Sao_Paulo")
            assertThat(relatoJson).contains("wifi")
            assertThat(relatoJson).contains("alarmeExatoDisponivel")

            assertThat(zip.readText("logs.txt")).contains("Logs do app")
            assertThat(zip.readText("app/logs.txt")).contains("Logs do app")
        }
    }

    @Test
    fun `escrever deve manter zip valido quando um anexo falhar`() {
        val zipFile = File.createTempFile("chamado_test_falha", ".zip").apply { deleteOnExit() }

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            envelope = envelopeTeste,
            manifest = manifestTeste,
            relato = relatoTeste,
            historico = historicoTeste,
            respostaUsuario = null,
            chamadoMd = "Resumo",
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
            assertThat(zip.getEntry("relato.json")).isNotNull()
            assertThat(zip.getEntry("historico.json")).isNotNull()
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
            envelope = envelopeTeste,
            manifest = manifest,
            relato = relatoTeste,
            historico = historicoTeste,
            respostaUsuario = null,
            chamadoMd = "Resumo",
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

    @Test
    fun `relato json deve conter campos estruturados do dispositivo e sistema`() {
        val zipFile = File.createTempFile("chamado_relato_test", ".zip").apply { deleteOnExit() }

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            envelope = envelopeTeste,
            manifest = manifestTeste,
            relato = relatoTeste,
            historico = historicoTeste,
            respostaUsuario = null,
            chamadoMd = "Resumo",
            logs = "",
            anexos = emptyList(),
            gson = gson
        )

        ZipFile(zipFile).use { zip ->
            val relatoJson = zip.readText("relato.json")
            // Campos do chamado
            assertThat(relatoJson).contains("\"identificador\"")
            assertThat(relatoJson).contains("\"titulo\"")
            assertThat(relatoJson).contains("\"descricao\"")
            assertThat(relatoJson).contains("\"passosParaReproduzir\"")
            assertThat(relatoJson).contains("\"empregoId\"")
            // Seções de dispositivo e sistema
            assertThat(relatoJson).contains("\"dispositivo\"")
            assertThat(relatoJson).contains("\"android\"")
            assertThat(relatoJson).contains("\"sistema\"")
            assertThat(relatoJson).contains("\"arquiteturasSuportadas\"")
            assertThat(relatoJson).contains("\"patchSeguranca\"")
            assertThat(relatoJson).contains("\"memoriaDisponivelMb\"")
            assertThat(relatoJson).contains("\"armazenamentoDisponivelMb\"")
            assertThat(relatoJson).contains("\"redeConectada\"")
            assertThat(relatoJson).contains("\"tipoRede\"")
            assertThat(relatoJson).contains("\"nivelBateria\"")
            assertThat(relatoJson).contains("\"serial\"")
            assertThat(relatoJson).contains("\"buildId\"")
            assertThat(relatoJson).contains("\"permissoes\"")
        }
    }

    @Test
    fun `escrever deve incluir resposta usuario json quando for complemento`() {
        val zipFile =
            File.createTempFile("chamado_resposta_usuario", ".zip").apply { deleteOnExit() }
        val respostaUsuario = RespostaUsuarioExportacaoV2(
            chamadoId = "CHM-20260523-TEST01",
            packageRevision = 3,
            respondidoEm = "2026-05-23T12:00:00",
            usuario = UsuarioRelato(nome = "João da Silva", email = "joao@exemplo.com"),
            mensagem = "Seguem logs adicionais.",
            anexos = listOf("1_erro.png")
        )

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            envelope = envelopeTeste.copy(
                tipoPacote = "COMPLEMENTO_USUARIO",
                packageRevision = 3,
                payload = envelopeTeste.payload.copy(arquivoPrincipal = "resposta_usuario.json")
            ),
            manifest = manifestTeste.copy(tipo = "CHAMADO_RESPOSTA_USUARIO", sequencia = 3),
            relato = relatoTeste,
            historico = historicoTeste,
            respostaUsuario = respostaUsuario,
            chamadoMd = "Resumo",
            logs = "Logs",
            anexos = emptyList(),
            gson = gson
        )

        ZipFile(zipFile).use { zip ->
            assertThat(zip.getEntry("resposta_usuario.json")).isNotNull()
            assertThat(zip.readText("resposta_usuario.json")).contains("Seguem logs adicionais.")
        }
    }

    private fun ZipFile.readText(entryName: String): String =
        getInputStream(getEntry(entryName)).bufferedReader().use { it.readText() }
}
