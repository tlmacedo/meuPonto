package br.com.tlmacedo.meuponto.data.service.chamado

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoEnvelopeV2
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoPacoteAppInfo
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoPacotePayload
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.DESTINO_APP_DESKTOP
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoEventoV2
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoExportacaoV2
import br.com.tlmacedo.meuponto.domain.model.chamado.ManifestSaida
import br.com.tlmacedo.meuponto.domain.model.chamado.ORIGEM_APP_MOBILE
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RelatoSaida
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaUsuarioExportacaoV2
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_CHAMADO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_CHAMADO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_COMPLEMENTO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.UsuarioRelato
import br.com.tlmacedo.meuponto.domain.texto.PtBrFixo
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.util.logging.AppLogCollector
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.InputStream
import java.text.Normalizer
import java.time.LocalDateTime
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoPackageService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val syncHasher: ChamadoSyncHasher,
    private val appLogCollector: AppLogCollector,
    private val deviceInfoCollector: ChamadoDeviceInfoCollector,
    // Ponte temporária (C-88): os rótulos de categoria e prioridade entram no pacote sempre em pt-BR, como antes.
    @PtBrFixo private val textosPtBr: Textos
) {
    private val gson = Gson()

    fun criarPacote(params: ChamadoPackageParams): ChamadoPackageResult {
        val outputDir = File(context.cacheDir, CHAMADOS_DIR).apply { mkdirs() }
        val zipFile =
            File(outputDir, nomeArquivoZip(params.identificador, params.titulo, params.sequencia))
        Timber.i(
            "Gerando pacote de chamado identificador=%s tipo=%s sequencia=%d anexos=%d",
            params.identificador,
            params.tipo,
            params.sequencia,
            params.anexos.size
        )
        val logs = appLogCollector.collect(MAX_LOG_CHARS)
        val relato = criarRelato(params)
        val manifest = criarManifest(params)
        val envelope = criarEnvelopeV2(params)
        val historico = criarHistorico(params)
        val respostaUsuario = criarRespostaUsuario(params)
        val chamadoMd = criarChamadoMd(params)
        val anexos = params.anexos.mapIndexed { index, uri ->
            ChamadoAnexoZipInput(
                name = "anexos/${nomeAnexo(index, uri)}",
                sourceDescription = uri.toString(),
                openStream = { context.contentResolver.openInputStream(uri) }
            )
        }

        ChamadoZipWriter.escrever(
            zipFile = zipFile,
            envelope = envelope,
            manifest = manifest,
            relato = relato,
            historico = historico,
            respostaUsuario = respostaUsuario,
            chamadoMd = chamadoMd,
            logs = logs,
            anexos = anexos,
            gson = gson
        )
        Timber.i(
            "Pacote de chamado gerado identificador=%s arquivo=%s tamanhoBytes=%d",
            params.identificador,
            zipFile.name,
            zipFile.length()
        )

        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            zipFile
        )

        return ChamadoPackageResult(fileName = zipFile.name, uri = uri)
    }

    private fun criarManifest(params: ChamadoPackageParams): ManifestSaida = ManifestSaida(
        tipo = params.tipo,
        identificador = params.identificador,
        sequencia = params.sequencia,
        tokenSync = params.tokenSync,
        usuarioEmailHash = syncHasher.hashEmail(params.usuario.email),
        criadoEm = params.criadoEm.toString(),
        appVersion = BuildConfig.VERSION_NAME,
        appVersionCode = BuildConfig.VERSION_CODE
    )

    private fun criarRelato(params: ChamadoPackageParams): RelatoSaida {
        val tipoLabel = when (params.tipo) {
            TIPO_CHAMADO_USUARIO -> "Abertura"
            else -> "Resposta do usuário"
        }
        return RelatoSaida(
            chamado = ChamadoRelato(
                identificador = params.identificador,
                tipo = params.tipo,
                tipoLabel = tipoLabel,
                sequencia = params.sequencia,
                criadoEm = params.criadoEm.toString(),
                titulo = params.titulo,
                categoria = params.categoria.name,
                categoriaLabel = textosPtBr.de(params.categoria.texto()),
                prioridade = params.prioridade.name,
                prioridadeLabel = textosPtBr.de(params.prioridade.texto()),
                descricao = params.descricao,
                passosParaReproduzir = params.passosParaReproduzir?.takeIf { it.isNotBlank() },
                empregoId = params.empregoId
            ),
            usuario = UsuarioRelato(
                nome = params.usuario.nome,
                email = params.usuario.email
            ),
            app = deviceInfoCollector.app(),
            dispositivo = deviceInfoCollector.dispositivo(),
            android = deviceInfoCollector.android(),
            sistema = deviceInfoCollector.sistema()
        )
    }

    private fun criarEnvelopeV2(params: ChamadoPackageParams): ChamadoEnvelopeV2 {
        val packageRevision = params.sequencia.coerceAtLeast(1)
        return ChamadoEnvelopeV2(
            tipoPacote = if (params.tipo == TIPO_CHAMADO_USUARIO) {
                TIPO_PACOTE_CHAMADO_USUARIO
            } else {
                TIPO_PACOTE_COMPLEMENTO_USUARIO
            },
            chamadoId = params.identificador,
            titulo = params.titulo,
            slug = sanitizarNome(params.titulo).ifBlank { "sem_titulo" }.take(80),
            packageRevision = packageRevision,
            geradoEm = LocalDateTime.now().toString(),
            origem = ORIGEM_APP_MOBILE,
            destino = DESTINO_APP_DESKTOP,
            app = ChamadoPacoteAppInfo(
                nome = "Meu Ponto",
                packageName = BuildConfig.APPLICATION_ID,
                versaoOrigem = BuildConfig.VERSION_NAME,
                codigoVersaoOrigem = BuildConfig.VERSION_CODE
            ),
            payload = ChamadoPacotePayload(
                arquivoPrincipal = if (params.tipo == TIPO_CHAMADO_USUARIO) {
                    "relato.json"
                } else {
                    "resposta_usuario.json"
                },
                documentoHumano = "chamado.md",
                historico = "historico.json"
            )
        )
    }

    private fun criarChamadoMd(params: ChamadoPackageParams): String = buildString {
        appendLine("# Chamado: ${params.identificador}")
        appendLine()
        appendLine("## Informações Gerais")
        appendLine("- **Título**: ${params.titulo}")
        appendLine("- **Categoria**: ${textosPtBr.de(params.categoria.texto())}")
        appendLine("- **Prioridade**: ${textosPtBr.de(params.prioridade.texto())}")
        appendLine("- **Status Atual**: ${params.tipo}")
        appendLine("- **Criado em**: ${params.criadoEm}")
        appendLine()
        appendLine("## Relato do Usuário")
        appendLine(params.descricao)
        appendLine()
        params.passosParaReproduzir?.takeIf { it.isNotBlank() }?.let {
            appendLine("## Passos para Reproduzir")
            appendLine(it)
            appendLine()
        }
        appendLine("---")
        appendLine("Gerado pelo Meu Ponto v${BuildConfig.VERSION_NAME} em ${LocalDateTime.now()}")
    }

    private fun criarHistorico(params: ChamadoPackageParams): HistoricoExportacaoV2 =
        HistoricoExportacaoV2(
            chamadoId = params.identificador,
            eventos = params.historico.map { item ->
                HistoricoEventoV2(
                    id = item.id,
                    criadoEm = item.criadoEm.toString(),
                    autor = item.autor,
                    mensagem = item.mensagem,
                    statusAnterior = item.statusAnterior?.name,
                    statusNovo = item.statusNovo.name
                )
            }
        )

    private fun criarRespostaUsuario(params: ChamadoPackageParams): RespostaUsuarioExportacaoV2? {
        if (params.tipo == TIPO_CHAMADO_USUARIO) return null
        return RespostaUsuarioExportacaoV2(
            chamadoId = params.identificador,
            packageRevision = params.sequencia.coerceAtLeast(1),
            respondidoEm = LocalDateTime.now().toString(),
            usuario = UsuarioRelato(
                nome = params.usuario.nome,
                email = params.usuario.email
            ),
            mensagem = params.descricao,
            anexos = params.anexos.mapIndexed { index, uri -> nomeAnexo(index, uri) }
        )
    }

    private fun nomeArquivoZip(
        identificador: String,
        titulo: String,
        sequencia: Int
    ): String {
        val idSeguro = sanitizarIdentificadorChamado(identificador)
        val tituloSeguro = sanitizarNome(titulo)
            .ifBlank { "sem_titulo" }
            .take(60)
            .trim('_', '.', '-')

        val revisao = sequencia.coerceAtLeast(1)
        val sufixoRevisao = if (revisao > 1) {
            "_rev${revisao.toString().padStart(2, '0')}"
        } else {
            ""
        }

        return "${idSeguro}_${tituloSeguro}${sufixoRevisao}.zip"
    }

    private fun nomeAnexo(index: Int, uri: Uri): String {
        val displayName = buscarDisplayName(uri)
        val baseName = displayName ?: uri.lastPathSegment ?: "anexo_${index + 1}"
        val nomeSeguro = sanitizarNome(baseName).ifBlank { "anexo_${index + 1}" }
        return "${index + 1}_${nomeSeguro.take(90)}"
    }

    private fun buscarDisplayName(uri: Uri): String? =
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) cursor.getString(index) else null
                    } else {
                        null
                    }
                }
        }.getOrNull()

    private fun sanitizarNome(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9._-]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.', '-')


    private fun sanitizarIdentificadorChamado(value: String): String =
        value
            .trim()
            .replace(Regex("[^A-Za-z0-9-]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.', '-')
            .uppercase(Locale.ROOT)

    companion object {
        private const val CHAMADOS_DIR = "chamados"
        private const val MAX_LOG_CHARS = 50_000
    }
}

internal object ChamadoZipWriter {
    fun escrever(
        zipFile: File,
        envelope: ChamadoEnvelopeV2,
        manifest: ManifestSaida,
        relato: RelatoSaida,
        historico: HistoricoExportacaoV2,
        respostaUsuario: RespostaUsuarioExportacaoV2?,
        chamadoMd: String,
        logs: String,
        anexos: List<ChamadoAnexoZipInput>,
        gson: Gson
    ) {
        val falhasAnexos = mutableListOf<String>()

        ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
            zip.putTextEntry("chamado.json", gson.toJson(envelope))
            zip.putTextEntry("historico.json", gson.toJson(historico))
            zip.putTextEntry("chamado.md", chamadoMd)
            zip.putTextEntry("app/logs.txt", logs)
            // manifest.json — lido pelo app ao importar resposta
            zip.putTextEntry("manifest.json", gson.toJson(manifest))
            // relato.json — substitui relato.txt, estruturado em JSON para fácil triagem
            zip.putTextEntry("relato.json", gson.toJson(relato))
            zip.putTextEntry("logs.txt", logs)
            if (respostaUsuario != null) {
                zip.putTextEntry("resposta_usuario.json", gson.toJson(respostaUsuario))
            }

            anexos.forEachIndexed { index, anexo ->
                runCatching {
                    anexo.openStream().use { input ->
                        requireNotNull(input) { "Não foi possível abrir o anexo." }
                        zip.putNextEntry(ZipEntry(anexo.name))
                        input.copyTo(zip)
                        zip.closeEntry()
                    }
                }.onFailure { erro ->
                    Timber.w(erro, "Falha ao empacotar anexo de chamado")
                    falhasAnexos += "Anexo ${index + 1} (${anexo.sourceDescription}): ${erro.message ?: erro::class.java.simpleName}"
                }
            }

            if (falhasAnexos.isNotEmpty()) {
                zip.putTextEntry("anexos/falhas.txt", falhasAnexos.joinToString(separator = "\n"))
            }
        }
    }
}

internal data class ChamadoAnexoZipInput(
    val name: String,
    val sourceDescription: String,
    val openStream: () -> InputStream?
)

data class ChamadoPackageParams(
    val identificador: String,
    val titulo: String,
    val descricao: String,
    val passosParaReproduzir: String?,
    val categoria: CategoriaChamado,
    val prioridade: PrioridadeChamado,
    val usuario: Usuario,
    val anexos: List<Uri>,
    val criadoEm: LocalDateTime,
    /** ID do vínculo empregatício associado ao chamado, se houver. */
    val empregoId: Long? = null,
    /** Token HMAC-SHA256 gerado na criação do chamado. Incluído no manifest.json. */
    val tokenSync: String = "",
    /** Número de sequência deste ZIP (1 = abertura, 3+ = respostas do usuário). */
    val sequencia: Int = 1,
    /** Tipo do ZIP: CHAMADO_USUARIO para abertura, CHAMADO_RESPOSTA_USUARIO para respostas. */
    val tipo: String = TIPO_CHAMADO_USUARIO,
    /** Histórico local atual usado para exportar historico.json no protocolo V2. */
    val historico: List<HistoricoChamado> = emptyList()
)

data class ChamadoPackageResult(
    val fileName: String,
    val uri: Uri
)

private fun ZipOutputStream.putTextEntry(name: String, content: String) {
    putNextEntry(ZipEntry(name))
    write(content.toByteArray(Charsets.UTF_8))
    closeEntry()
}
