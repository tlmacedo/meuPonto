// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/notificacao/CatalogoMensagensRemoto.kt
package br.com.tlmacedo.meuponto.data.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.CatalogoMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.repository.CatalogoMensagensProvider
import br.com.tlmacedo.meuponto.domain.repository.ResultadoSincronizacao
import br.com.tlmacedo.meuponto.domain.repository.SincronizadorCatalogoMensagens
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.RegrasEscolhaMensagem
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.Instant

private const val TAG = "CatalogoMensagens"

/** Resposta de uma busca do catálogo. */
sealed interface RespostaCatalogo {
    data class Corpo(val json: String, val etag: String?) : RespostaCatalogo
    data object NaoModificado : RespostaCatalogo
    data class Falha(val motivo: String) : RespostaCatalogo
}

/** Abstrai o HTTP para permitir teste sem rede. */
interface CatalogoHttpFetcher {
    fun buscar(url: String, etag: String?): RespostaCatalogo
}

/** GET condicional (If-None-Match) com limite de tamanho. Nunca lança. */
class OkHttpCatalogoFetcher(private val client: OkHttpClient) : CatalogoHttpFetcher {
    override fun buscar(url: String, etag: String?): RespostaCatalogo = try {
        val pedido = Request.Builder().url(url).get()
            .apply { if (!etag.isNullOrBlank()) header("If-None-Match", etag) }
            .build()
        client.newCall(pedido).execute().use { resposta ->
            when {
                // Um redirect https -> http não pode ser aceito: o conteúdo viajou sem criptografia.
                !resposta.request.url.isHttps -> RespostaCatalogo.Falha(textoTecnico("redirecionado para HTTP"))
                resposta.code == 304 -> RespostaCatalogo.NaoModificado
                !resposta.isSuccessful -> RespostaCatalogo.Falha(textoTecnico("HTTP ${resposta.code}"))
                else -> {
                    val corpo = resposta.body ?: return@use RespostaCatalogo.Falha(textoTecnico("sem corpo"))
                    val tamanho = corpo.contentLength()
                    if (tamanho > CatalogoMensagensParser.TAMANHO_MAXIMO_BYTES) {
                        return@use RespostaCatalogo.Falha(textoTecnico("arquivo maior que o limite"))
                    }
                    val texto = corpo.string()
                    if (texto.toByteArray(Charsets.UTF_8).size > CatalogoMensagensParser.TAMANHO_MAXIMO_BYTES) {
                        RespostaCatalogo.Falha(textoTecnico("arquivo maior que o limite"))
                    } else {
                        RespostaCatalogo.Corpo(texto, resposta.header("ETag"))
                    }
                }
            }
        }
    } catch (e: Exception) {
        RespostaCatalogo.Falha(e.message ?: e::class.java.simpleName)
    }
}

/**
 * Catálogo remoto de mensagens de notificação: baixa, valida, guarda em cache (gravação atômica)
 * e fornece as candidatas. Sem cache válido, ou sem mensagens disponíveis para o tipo,
 * usa a reserva [embutidas].
 */
class CatalogoMensagensRemoto(
    private val diretorio: File,
    private val fetcher: CatalogoHttpFetcher,
    private val manifestUrl: String,
    private val versionCode: Int,
    private val relogio: Clock = Clock.systemUTC(),
    private val embutidas: (TipoNotificacaoPonto) -> List<ModeloMensagemNotificacao> =
        { CatalogoMensagensNotificacao.porTipo(it) }
) : CatalogoMensagensProvider, SincronizadorCatalogoMensagens {

    private data class Meta(val etag: String? = null, val ultimaSincronizacaoMs: Long = 0L)

    private val gson = Gson()
    private val mutex = Mutex()
    private val arquivoCatalogo get() = File(diretorio, "mensagens.json")
    private val arquivoMeta get() = File(diretorio, "mensagens.meta.json")

    @Volatile
    private var mensagens: List<MensagemRemota>? = null

    override fun candidatas(
        tipo: TipoNotificacaoPonto,
        tom: TomMensagensNotificacao
    ): List<ModeloMensagemNotificacao> {
        val agora = Instant.now(relogio)
        // URL vazia/não HTTPS = recurso desligado: ignora qualquer cache antigo (chave de emergência).
        val remotas = (if (recursoAtivo()) mensagens ?: carregarDoCache() else emptyList())
            .filter { it.modelo.tipo == tipo && it.disponivel(agora, versionCode) }
            .map { it.modelo }
        return RegrasEscolhaMensagem.candidatas(remotas, embutidas(tipo), tom)
    }

    override suspend fun sincronizar(forcar: Boolean): ResultadoSincronizacao =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    sincronizarInterno(forcar)
                } catch (e: Exception) {
                    Timber.tag(TAG).w(e, "sync_failed")
                    ResultadoSincronizacao.FALHA
                }
            }
        }

    private fun sincronizarInterno(forcar: Boolean): ResultadoSincronizacao {
        val url = manifestUrl.trim()
        if (url.isBlank() || !ehHttps(url)) {
            Timber.tag(TAG).d("recurso desativado (URL vazia ou não HTTPS)")
            synchronized(this) {
                runCatching { arquivoCatalogo.delete(); arquivoMeta.delete() }
                mensagens = emptyList()
            }
            return ResultadoSincronizacao.DESATIVADO
        }
        diretorio.mkdirs()
        // Cache só conta se existir e for válido; arquivo corrompido é tratado como ausente (e substituído).
        val temCache = cacheValido()
        val meta = lerMeta()
        val agoraMs = relogio.millis()
        if (!forcar && temCache && agoraMs - meta.ultimaSincronizacaoMs < SEIS_HORAS_MS) {
            return ResultadoSincronizacao.FRESCO
        }

        return when (val resposta = fetcher.buscar(url, if (temCache) meta.etag else null)) {
            is RespostaCatalogo.NaoModificado -> {
                gravarMeta(Meta(meta.etag, agoraMs))
                ResultadoSincronizacao.NAO_MODIFICADO
            }

            is RespostaCatalogo.Falha -> {
                Timber.tag(TAG).w("sync_failed motivo=%s", resposta.motivo)
                ResultadoSincronizacao.FALHA
            }

            is RespostaCatalogo.Corpo -> when (val parse = CatalogoMensagensParser.parse(resposta.json)) {
                is ResultadoParse.Rejeitado -> {
                    Timber.tag(TAG).w("catalogo_rejeitado motivo=%s", parse.motivo)
                    ResultadoSincronizacao.FALHA
                }

                is ResultadoParse.Ok -> {
                    parse.catalogo.descartadas.forEach { Timber.tag(TAG).w("descartada: %s", it) }
                    // Mesmo lock da carga do cache: evita que uma leitura antiga sobrescreva a memória nova.
                    synchronized(this) {
                        gravarAtomico(arquivoCatalogo, resposta.json)
                        gravarMeta(Meta(resposta.etag, agoraMs))
                        mensagens = parse.catalogo.mensagens
                    }
                    ResultadoSincronizacao.ATUALIZADO
                }
            }
        }
    }

    private fun recursoAtivo(): Boolean = manifestUrl.isNotBlank() && ehHttps(manifestUrl.trim())

    private fun carregarDoCache(): List<MensagemRemota> = synchronized(this) {
        mensagens ?: run {
            val carregadas = try {
                if (arquivoCatalogo.exists()) {
                    when (val parse = CatalogoMensagensParser.parse(arquivoCatalogo.readText())) {
                        is ResultadoParse.Ok -> parse.catalogo.mensagens
                        is ResultadoParse.Rejeitado -> emptyList()
                    }
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                Timber.tag(TAG).w(e, "falha ao ler o cache")
                emptyList()
            }
            mensagens = carregadas
            carregadas
        }
    }

    private fun cacheValido(): Boolean = try {
        arquivoCatalogo.exists() && CatalogoMensagensParser.parse(arquivoCatalogo.readText()) is ResultadoParse.Ok
    } catch (e: Exception) {
        false
    }

    private fun lerMeta(): Meta = try {
        if (arquivoMeta.exists()) gson.fromJson(arquivoMeta.readText(), Meta::class.java) ?: Meta() else Meta()
    } catch (e: Exception) {
        Meta()
    }

    private fun gravarMeta(meta: Meta) = gravarAtomico(arquivoMeta, gson.toJson(meta))

    private fun gravarAtomico(alvo: File, conteudo: String) {
        val temporario = File(alvo.parentFile, alvo.name + ".tmp")
        temporario.writeText(conteudo)
        Files.move(
            temporario.toPath(), alvo.toPath(),
            StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE
        )
    }

    private fun ehHttps(valor: String): Boolean =
        runCatching { URI(valor).scheme.equals("https", ignoreCase = true) }.getOrDefault(false)

    private companion object {
        const val SEIS_HORAS_MS = 6 * 60 * 60 * 1000L
    }
}
