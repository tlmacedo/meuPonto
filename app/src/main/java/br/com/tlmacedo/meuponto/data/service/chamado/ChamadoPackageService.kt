package br.com.tlmacedo.meuponto.data.service.chamado

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.InputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoPackageService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun criarPacote(params: ChamadoPackageParams): ChamadoPackageResult {
        val outputDir = File(context.cacheDir, CHAMADOS_DIR).apply { mkdirs() }
        val zipFile = File(outputDir, "${nomeArquivoZip(params.identificador, params.titulo)}.zip")
        val logs = coletarLogs()
        val relato = criarRelato(params)
        val anexos = params.anexos.mapIndexed { index, uri ->
            ChamadoAnexoZipInput(
                name = "anexos/${nomeAnexo(index, uri)}",
                sourceDescription = uri.toString(),
                openStream = { context.contentResolver.openInputStream(uri) }
            )
        }

        ChamadoZipWriter.escrever(zipFile, relato, logs, anexos)

        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            zipFile
        )

        return ChamadoPackageResult(fileName = zipFile.name, uri = uri)
    }

    private fun criarRelato(params: ChamadoPackageParams): String {
        val criadoEm = params.criadoEm.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
        return """
            Chamado: ${params.identificador}
            Criado em: $criadoEm
            
            Usuário: ${params.usuario.nome}
            E-mail: ${params.usuario.email}
            
            Título: ${params.titulo}
            Categoria: ${params.categoria.label}
            Prioridade: ${params.prioridade.label}
            
            Descrição:
            ${params.descricao}
            
            Passos para reproduzir:
            ${params.passosParaReproduzir?.takeIf { it.isNotBlank() } ?: "Não informado"}
            
            Informações do aplicativo e dispositivo:
            App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})
            Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
            Dispositivo: ${Build.MANUFACTURER} ${Build.MODEL}
        """.trimIndent()
    }

    private fun coletarLogs(): String =
        runCatching {
            val process = Runtime.getRuntime().exec("logcat -d")
            process.inputStream.bufferedReader().use { it.readText() }.takeLast(MAX_LOG_CHARS)
        }.getOrElse { erro ->
            "Erro ao coletar logs: ${erro.message ?: erro::class.java.simpleName}"
        }

    private fun nomeArquivoZip(identificador: String, titulo: String): String {
        val tituloSeguro = sanitizarNome(titulo).ifBlank { "sem_titulo" }.take(60)
        return "chamado_${sanitizarNome(identificador)}_$tituloSeguro"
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
        value
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9._-]+"), "_")
            .trim('_', '.', '-')

    companion object {
        private const val CHAMADOS_DIR = "chamados"
        private const val MAX_LOG_CHARS = 50_000
    }
}

internal object ChamadoZipWriter {
    fun escrever(
        zipFile: File,
        relato: String,
        logs: String,
        anexos: List<ChamadoAnexoZipInput>
    ) {
        val falhasAnexos = mutableListOf<String>()

        ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
            zip.putTextEntry("relato.txt", relato)
            zip.putTextEntry("logs.txt", logs)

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
    val criadoEm: LocalDateTime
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
