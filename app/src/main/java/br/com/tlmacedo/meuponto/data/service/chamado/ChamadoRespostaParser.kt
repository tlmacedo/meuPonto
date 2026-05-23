// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/service/chamado/ChamadoRespostaParser.kt
package br.com.tlmacedo.meuponto.data.service.chamado

import android.content.Context
import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.chamado.ManifestEntrada
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Faz o parsing do arquivo manifest.json contido num ZIP de resposta enviado pela equipe
 * de suporte. Não acessa o banco de dados — apenas lê e desserializa o conteúdo do arquivo.
 *
 * A validação de negócio (tokenSync, sequência, etc.) fica em [ImportarRespostaChamadoUseCase].
 */
@Singleton
class ChamadoRespostaParser @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val gson = Gson()

    /**
     * Abre o ZIP apontado pelo [uri], localiza o arquivo [MANIFEST_ENTRY] e o desserializa
     * como [ManifestEntrada].
     *
     * @return [Result.success] com o manifesto, ou [Result.failure] com mensagem descritiva.
     */
    fun parsear(uri: Uri): Result<ManifestEntrada> = runCatching {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: return Result.failure(Exception("Não foi possível abrir o arquivo selecionado."))

        inputStream.buffered().use { buffered ->
            ZipInputStream(buffered).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == MANIFEST_ENTRY) {
                        val json = zip.bufferedReader(Charsets.UTF_8).readText()
                        val manifest = gson.fromJson(json, ManifestEntrada::class.java)
                        return Result.success(manifest)
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
                return Result.failure(
                    Exception(
                        "Arquivo inválido: o ZIP não contém o arquivo '$MANIFEST_ENTRY'. " +
                            "Certifique-se de que é uma resposta oficial da equipe de suporte."
                    )
                )
            }
        }
    }.onFailure { e ->
        Timber.e(e, "Erro ao parsear ZIP de resposta de chamado")
    }.mapFailure { e ->
        Exception("Erro ao ler o arquivo: ${e.message ?: e::class.java.simpleName}", e)
    }

    companion object {
        const val MANIFEST_ENTRY = "manifest.json"
    }
}

/** Transforma a exceção de um [Result.failure] sem alterar um [Result.success]. */
private fun <T> Result<T>.mapFailure(transform: (Throwable) -> Throwable): Result<T> =
    if (isFailure) Result.failure(transform(exceptionOrNull()!!)) else this
