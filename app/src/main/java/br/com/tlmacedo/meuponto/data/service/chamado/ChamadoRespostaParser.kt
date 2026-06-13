package br.com.tlmacedo.meuponto.data.service.chamado

import android.content.Context
import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoEnvelopeV2
import br.com.tlmacedo.meuponto.domain.model.chamado.ManifestEntrada
import br.com.tlmacedo.meuponto.domain.model.chamado.RetornoChamadoV2
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoRespostaParser @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun parsear(uri: Uri): Result<ChamadoParsedPackage> {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: return Result.failure(Exception("Não foi possível abrir o arquivo selecionado."))
        return parseZip(inputStream)
            .onFailure { e ->
                Timber.e(e, "Erro ao parsear ZIP de resposta de chamado")
            }
            .mapFailure { e ->
                Exception("Erro ao ler o arquivo: ${e.message ?: e::class.java.simpleName}", e)
            }
    }

    companion object {
        private val gson = Gson()

        private const val MAX_ZIP_CONTENT_SIZE = 10 * 1024 * 1024 // 10MB
        private val EXTENSOES_TEXTO = setOf("json", "txt", "md")

        const val MANIFEST_ENTRY = "manifest.json"
        const val CHAMADO_ENTRY = "chamado.json"

        fun parseZip(inputStream: InputStream): Result<ChamadoParsedPackage> = runCatching {
            val entries = linkedMapOf<String, String>()
            var totalSize = 0L

            inputStream.buffered().use { buffered ->
                ZipInputStream(buffered).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        validarEntry(entry.name)
                        if (!entry.isDirectory) {
                            val extensao = entry.name.substringAfterLast('.', "").lowercase()
                            if (extensao in EXTENSOES_TEXTO) {
                                val content = zip.bufferedReader(Charsets.UTF_8).readText()
                                entries[entry.name] = content
                                totalSize += content.length
                            } else {
                                entries[entry.name] = "[Arquivo Binário]"
                                totalSize += entry.size.coerceAtLeast(0)
                            }

                            if (totalSize > MAX_ZIP_CONTENT_SIZE) {
                                throw Exception("O pacote excede o tamanho máximo permitido.")
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }

            val chamadoJson = entries[CHAMADO_ENTRY]
            if (chamadoJson != null) {
                val envelope = gson.fromJson(chamadoJson, ChamadoEnvelopeV2::class.java)
                val payloadName = envelope.payload.arquivoPrincipal
                val retorno = entries[payloadName]?.let {
                    gson.fromJson(it, RetornoChamadoV2::class.java)
                }
                val documentoHumano = envelope.payload.documentoHumano?.let { entries[it] }
                return@runCatching ChamadoParsedPackage(
                    envelopeV2 = envelope,
                    retornoV2 = retorno,
                    manifestEntrada = entries[MANIFEST_ENTRY]?.let {
                        gson.fromJson(it, ManifestEntrada::class.java)
                    },
                    documentoHumano = documentoHumano,
                    entryNames = entries.keys
                )
            }

            val manifestJson = entries[MANIFEST_ENTRY]
                ?: throw Exception("Não foi encontrado chamado.json nem manifest.json no pacote.")

            val manifest = gson.fromJson(manifestJson, ManifestEntrada::class.java)
            ChamadoParsedPackage(
                envelopeV2 = null,
                retornoV2 = null,
                manifestEntrada = manifest,
                documentoHumano = null,
                entryNames = entries.keys
            )
        }

        private fun validarEntry(name: String) {
            val normalized = name.replace('\\', '/')
            require(!normalized.startsWith("/")) {
                "O pacote contém caminhos inválidos e foi bloqueado por segurança."
            }
            require(!Regex("^[A-Za-z]:/").containsMatchIn(normalized)) {
                "O pacote contém caminhos inválidos e foi bloqueado por segurança."
            }
            require(!normalized.split('/').any { it == ".." }) {
                "O pacote contém caminhos inválidos e foi bloqueado por segurança."
            }
        }
    }
}

data class ChamadoParsedPackage(
    val envelopeV2: ChamadoEnvelopeV2?,
    val retornoV2: RetornoChamadoV2?,
    val manifestEntrada: ManifestEntrada?,
    val documentoHumano: String?,
    val entryNames: Collection<String>
)

private fun <T> Result<T>.mapFailure(transform: (Throwable) -> Throwable): Result<T> =
    if (isFailure) Result.failure(transform(exceptionOrNull()!!)) else this
