package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.splash.CachedRemoteSplashRecord
import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashManifest
import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashManifestItem
import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashPlayback
import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashType
import br.com.tlmacedo.meuponto.domain.repository.RemoteSplashRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class RemoteSplashRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val gson: Gson
) : RemoteSplashRepository {

    private val cacheDir: File
        get() = File(context.filesDir, CACHE_DIR_NAME).apply { mkdirs() }

    private val metadataFile: File
        get() = File(cacheDir, METADATA_FILE_NAME)

    private val cacheListType = object : TypeToken<List<CachedRemoteSplashRecord>>() {}.type

    override suspend fun sincronizarCache() {
        withContext(Dispatchers.IO) {
            val manifestUrl = BuildConfig.SPLASH_MANIFEST_URL.trim()
            if (manifestUrl.isBlank()) {
                Timber.d("Splash remota desativada: SPLASH_MANIFEST_URL vazio.")
                return@withContext
            }

            if (!isHttpsUrl(manifestUrl)) {
                Timber.w("Manifest de splash ignorado: URL precisa ser HTTPS.")
                return@withContext
            }

            runCatching {
                val manifest = baixarManifest(manifestUrl)
                val baseHost = URI(manifestUrl).host.orEmpty()
                atualizarCache(manifest, baseHost)
            }.onFailure { erro ->
                /*
                 * Falhas de rede/manifest nunca devem afetar a abertura do app.
                 * A splash local continua sendo o fallback seguro.
                 */
                Timber.w(erro, "Falha ao sincronizar splash remota.")
            }
        }
    }

    override suspend fun obterSplashParaExibicao(
        exibirSplashNormal: Boolean
    ): RemoteSplashPlayback? = withContext(Dispatchers.IO) {
        val agora = Instant.now()
        val records = lerCache()
            .filter { it.active }
            .filter { File(cacheDir, it.fileName).exists() }
            .filter { versaoCompatível(it) }
            .filter { janelaAtiva(it, agora) }

        val mandatory = selecionarSemRepetir(
            candidates = records
                .filter { it.type == RemoteSplashType.MANDATORY }
                .filter { campanhaPodeExibir(it, agora) }
        )

        if (mandatory != null) {
            Timber.d(
                "Splash remota MANDATORY selecionada: id=%s version=%s views=%s",
                mandatory.id,
                mandatory.version,
                mandatory.views
            )
            return@withContext mandatory.toPlayback()
        }

        if (!exibirSplashNormal) {
            return@withContext null
        }

        selecionarSemRepetir(
            candidates = records.filter { it.type == RemoteSplashType.NORMAL }
        )?.also { selecionada ->
            Timber.d(
                "Splash remota NORMAL selecionada: id=%s version=%s views=%s",
                selecionada.id,
                selecionada.version,
                selecionada.views
            )
        }?.toPlayback()
    }

    override suspend fun registrarExibicao(splashId: String) {
        withContext(Dispatchers.IO) {
            val agora = Instant.now().toEpochMilli()
            val atualizados = lerCache().map { record ->
                if (record.id == splashId) {
                    record.copy(
                        views = record.views + 1,
                        lastShownAtEpochMillis = agora
                    )
                } else {
                    record
                }
            }
            salvarCache(atualizados)
        }
    }

    private fun baixarManifest(manifestUrl: String): RemoteSplashManifest {
        val request = Request.Builder()
            .url(manifestUrl)
            .get()
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Manifest retornou HTTP ${response.code}.")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) {
                error("Manifest de splash vazio.")
            }
            return gson.fromJson(body, RemoteSplashManifest::class.java)
                ?: error("Manifest de splash inválido.")
        }
    }

    private fun atualizarCache(
        manifest: RemoteSplashManifest,
        baseHost: String
    ) {
        val existentes = lerCache().associateBy { "${it.id}:${it.version}" }
        val novosRegistros = mutableListOf<CachedRemoteSplashRecord>()
        val itensAtivos = manifest.items.orEmpty()
            .filter { it.active }
            .filter { itemValidoBasico(it, baseHost) }
            .filter { itemVersaoCompatível(it) }

        for (item in itensAtivos) {
            val id = item.id!!.trim()
            val key = "$id:${item.version}"
            val fileName = "${sanitizeFileName(id)}_${item.version}.mp4"
            val destino = File(cacheDir, fileName)
            val existente = existentes[key]

            if (!destino.exists()) {
                baixarEValidarVideo(item, destino)
            }

            if (destino.exists()) {
                novosRegistros += CachedRemoteSplashRecord(
                    id = id,
                    version = item.version,
                    type = RemoteSplashType.from(item.type),
                    active = true,
                    priority = item.priority,
                    minAppVersionCode = item.minAppVersionCode,
                    maxAppVersionCode = item.maxAppVersionCode,
                    startsAt = item.startsAt,
                    endsAt = item.endsAt,
                    fileName = fileName,
                    sha256 = item.sha256!!.lowercase(),
                    sizeBytes = item.sizeBytes,
                    durationMs = item.durationMs,
                    maxViews = item.maxViews,
                    cooldownHours = item.cooldownHours,
                    views = existente?.views ?: 0,
                    lastShownAtEpochMillis = existente?.lastShownAtEpochMillis
                )
            }
        }

        salvarCache(novosRegistros)
        removerArquivosAntigos(novosRegistros.map { it.fileName }.toSet())
    }

    private fun itemValidoBasico(
        item: RemoteSplashManifestItem,
        baseHost: String
    ): Boolean {
        val id = item.id?.trim()
        val url = item.videoUrl?.trim()
        val hash = item.sha256?.trim()

        if (id.isNullOrBlank() || url.isNullOrBlank() || hash.isNullOrBlank()) {
            Timber.w("Splash remota ignorada: id/url/hash ausente.")
            return false
        }

        if (!isHttpsUrl(url)) {
            Timber.w("Splash remota ignorada: vídeo precisa usar HTTPS. id=$id")
            return false
        }

        val videoHost = URI(url).host.orEmpty()
        if (baseHost.isNotBlank() && !videoHost.equals(baseHost, ignoreCase = true)) {
            Timber.w("Splash remota ignorada: host do vídeo difere do manifest. id=$id")
            return false
        }

        if (item.sizeBytes <= 0L || item.sizeBytes > MAX_VIDEO_BYTES) {
            Timber.w("Splash remota ignorada: tamanho inválido. id=$id size=${item.sizeBytes}")
            return false
        }

        if (item.durationMs !in MIN_DURATION_MS..MAX_DURATION_MS) {
            Timber.w("Splash remota ignorada: duração inválida. id=$id duration=${item.durationMs}")
            return false
        }

        return true
    }

    private fun baixarEValidarVideo(
        item: RemoteSplashManifestItem,
        destino: File
    ) {
        val tmp = File(cacheDir, "${destino.name}.download")
        tmp.delete()

        val request = Request.Builder()
            .url(item.videoUrl!!)
            .get()
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Vídeo ${item.id} retornou HTTP ${response.code}.")
            }

            val body = response.body ?: error("Vídeo ${item.id} sem corpo.")
            tmp.outputStream().use { output ->
                body.byteStream().use { input ->
                    input.copyTo(output)
                }
            }
        }

        val tamanho = tmp.length()
        if (tamanho != item.sizeBytes) {
            tmp.delete()
            error("Tamanho inválido para ${item.id}. esperado=${item.sizeBytes} atual=$tamanho")
        }

        val hash = sha256(tmp)
        if (!hash.equals(item.sha256, ignoreCase = true)) {
            tmp.delete()
            error("SHA-256 inválido para ${item.id}.")
        }

        if (destino.exists()) {
            destino.delete()
        }

        if (!tmp.renameTo(destino)) {
            tmp.delete()
            error("Não foi possível mover vídeo validado para cache: ${destino.name}")
        }
    }

    private fun lerCache(): List<CachedRemoteSplashRecord> {
        if (!metadataFile.exists()) return emptyList()
        return runCatching {
            gson.fromJson<List<CachedRemoteSplashRecord>>(
                metadataFile.readText(),
                cacheListType
            ).orEmpty()
        }.getOrElse {
            Timber.w(it, "Metadata de splash remota inválido. Limpando cache lógico.")
            emptyList()
        }
    }

    private fun salvarCache(records: List<CachedRemoteSplashRecord>) {
        metadataFile.writeText(gson.toJson(records))
    }

    private fun removerArquivosAntigos(arquivosValidos: Set<String>) {
        cacheDir.listFiles()
            ?.filter { it.isFile }
            ?.filter { it.name != METADATA_FILE_NAME }
            ?.filter { it.extension.equals("mp4", ignoreCase = true) }
            ?.filter { it.name !in arquivosValidos }
            ?.forEach { antigo ->
                Timber.d("Removendo splash remota antiga: ${antigo.name}")
                antigo.delete()
            }
    }

    private fun itemVersaoCompatível(item: RemoteSplashManifestItem): Boolean {
        val versionCode = BuildConfig.VERSION_CODE
        val min = item.minAppVersionCode
        val max = item.maxAppVersionCode
        return (min == null || versionCode >= min) &&
                (max == null || versionCode <= max)
    }

    private fun versaoCompatível(record: CachedRemoteSplashRecord): Boolean {
        val versionCode = BuildConfig.VERSION_CODE
        return (record.minAppVersionCode == null || versionCode >= record.minAppVersionCode) &&
                (record.maxAppVersionCode == null || versionCode <= record.maxAppVersionCode)
    }

    private fun janelaAtiva(
        record: CachedRemoteSplashRecord,
        agora: Instant
    ): Boolean {
        val start = parseInstant(record.startsAt)
        val end = parseInstant(record.endsAt)

        if (start != null && agora.isBefore(start)) return false
        if (end != null && agora.isAfter(end)) return false

        return true
    }

    /**
     * Seleciona a próxima splash sem ficar repetindo a mesma enquanto houver
     * outras opções elegíveis.
     *
     * Estratégia:
     * 1. encontra o menor número de visualizações entre os candidatos;
     * 2. mantém somente os menos vistos;
     * 3. sorteia um item entre eles.
     *
     * Com isso, se houver 5 vídeos ativos, todos tendem a aparecer uma vez
     * antes de qualquer um aparecer pela segunda vez.
     */
    private fun selecionarSemRepetir(
        candidates: List<CachedRemoteSplashRecord>
    ): CachedRemoteSplashRecord? {
        if (candidates.isEmpty()) return null

        val menorQuantidadeExibicoes = candidates.minOf { it.views }
        val menosExibidos = candidates.filter { it.views == menorQuantidadeExibicoes }

        return menosExibidos.random(Random.Default)
    }

    private fun campanhaPodeExibir(
        record: CachedRemoteSplashRecord,
        agora: Instant
    ): Boolean {
        val maxViews = record.maxViews ?: DEFAULT_MANDATORY_MAX_VIEWS
        if (record.views >= maxViews) return false

        val cooldownHours = record.cooldownHours ?: DEFAULT_MANDATORY_COOLDOWN_HOURS
        val lastShown = record.lastShownAtEpochMillis ?: return true
        val nextAllowed = Instant.ofEpochMilli(lastShown)
            .plusSeconds(cooldownHours * 60L * 60L)

        return !agora.isBefore(nextAllowed)
    }

    private fun CachedRemoteSplashRecord.toPlayback(): RemoteSplashPlayback =
        RemoteSplashPlayback(
            id = id,
            type = type,
            filePath = File(cacheDir, fileName).absolutePath,
            durationMs = durationMs
        )

    private fun parseInstant(value: String?): Instant? =
        value?.takeIf { it.isNotBlank() }?.let {
            runCatching { Instant.parse(it) }.getOrNull()
        }

    private fun isHttpsUrl(value: String): Boolean =
        runCatching {
            URI(value).scheme.equals("https", ignoreCase = true)
        }.getOrDefault(false)

    private fun sanitizeFileName(value: String): String =
        value.replace(Regex("[^A-Za-z0-9._-]"), "_")

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val CACHE_DIR_NAME = "remote_splashes"
        private const val METADATA_FILE_NAME = "metadata.json"

        private const val MAX_VIDEO_BYTES = 8L * 1024L * 1024L
        private const val MIN_DURATION_MS = 1_000L
        private const val MAX_DURATION_MS = 10_000L

        private const val DEFAULT_MANDATORY_MAX_VIEWS = 3
        private const val DEFAULT_MANDATORY_COOLDOWN_HOURS = 48L
    }
}
