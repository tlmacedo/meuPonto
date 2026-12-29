package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.splash.CachedRemoteSplashRecord
import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashManifest
import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashManifestItem
import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashPlayback
import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashType
import br.com.tlmacedo.meuponto.domain.repository.RemoteSplashRepository
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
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

            Timber.tag(REMOTE_SPLASH_TAG).d(
                "sync_started manifestUrl=%s appVersion=%d cacheDir=%s",
                manifestUrl,
                BuildConfig.VERSION_CODE,
                cacheDir.absolutePath
            )

            runCatching {
                val manifest = baixarManifest(manifestUrl)

                Timber.tag(REMOTE_SPLASH_TAG).d(
                    "manifest_received schemaVersion=%d updatedAt=%s items=%d",
                    manifest.schemaVersion,
                    manifest.updatedAt,
                    manifest.items.orEmpty().size
                )

                val baseHost = URI(manifestUrl).host.orEmpty()

                atualizarCache(manifest, baseHost)

                Timber.tag(REMOTE_SPLASH_TAG).d(
                    "sync_finished cacheRecords=%d",
                    lerCache().size
                )
            }.onFailure { erro ->
                /*
                 * Falhas de rede/manifest nunca devem afetar a abertura do app.
                 * A splash local continua sendo o fallback seguro.
                 */
                Timber.tag(REMOTE_SPLASH_TAG).w(
                    erro,
                    "sync_failed error=%s",
                    erro.message
                )
            }
        }
    }

    override suspend fun obterSplashParaExibicao(
        exibirSplashNormal: Boolean
    ): RemoteSplashPlayback? = withContext(Dispatchers.IO) {
        val agora = Instant.now()
        val allRecords = lerCache()

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "selection_started now=%s normalPreference=%s totalCacheRecords=%d",
            agora,
            exibirSplashNormal,
            allRecords.size
        )

        allRecords.forEach { record ->
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "cache_record id=%s version=%d type=%s active=%s priority=%d " +
                        "fileName=%s fileExists=%s appCompatible=%s startsAt=%s " +
                        "endsAt=%s views=%d maxViews=%s cooldownHours=%s lastShown=%s",
                record.id,
                record.version,
                record.type,
                record.active,
                record.priority,
                record.fileName,
                File(cacheDir, record.fileName).exists(),
                versaoCompatível(record),
                record.startsAt,
                record.endsAt,
                record.views,
                record.maxViews,
                record.cooldownHours,
                record.lastShownAtEpochMillis
            )
        }

        val activeRecords = allRecords.filter { record ->
            if (!record.active) {
                Timber.tag(REMOTE_SPLASH_TAG).d(
                    "item_rejected id=%s reason=INACTIVE",
                    record.id
                )
                false
            } else {
                true
            }
        }

        val fileAvailableRecords = activeRecords.filter { record ->
            val file = File(cacheDir, record.fileName)
            val exists = file.exists()

            if (!exists) {
                Timber.tag(REMOTE_SPLASH_TAG).w(
                    "item_rejected id=%s reason=FILE_NOT_FOUND file=%s",
                    record.id,
                    file.absolutePath
                )
            }

            exists
        }

        val compatibleRecords = fileAvailableRecords.filter { record ->
            val compatible = versaoCompatível(record)

            if (!compatible) {
                Timber.tag(REMOTE_SPLASH_TAG).d(
                    "item_rejected id=%s reason=APP_VERSION_NOT_COMPATIBLE " +
                            "appVersion=%d min=%s max=%s",
                    record.id,
                    BuildConfig.VERSION_CODE,
                    record.minAppVersionCode,
                    record.maxAppVersionCode
                )
            }

            compatible
        }

        val records = compatibleRecords.filter { record ->
            janelaAtiva(record, agora)
        }

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "selection_filter_summary total=%d active=%d fileAvailable=%d " +
                    "compatible=%d windowEligible=%d",
            allRecords.size,
            activeRecords.size,
            fileAvailableRecords.size,
            compatibleRecords.size,
            records.size
        )

        val mandatoryCandidates = records
            .filter { it.type == RemoteSplashType.MANDATORY }
            .filter { campanhaPodeExibir(it, agora) }

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "mandatory_candidates count=%d ids=%s",
            mandatoryCandidates.size,
            mandatoryCandidates.joinToString(",") { it.id }
        )

        val mandatory = selecionarSemRepetir(
            candidates = mandatoryCandidates
        )

        if (mandatory != null) {
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "mandatory_selected id=%s version=%d views=%d maxViews=%s file=%s",
                mandatory.id,
                mandatory.version,
                mandatory.views,
                mandatory.maxViews,
                File(cacheDir, mandatory.fileName).absolutePath
            )

            return@withContext mandatory.toPlayback()
        }

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "mandatory_not_selected"
        )

        if (!exibirSplashNormal) {
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "selection_finished result=NONE reason=NORMAL_DISABLED_BY_USER"
            )

            return@withContext null
        }

        val normalCandidates = records.filter {
            it.type == RemoteSplashType.NORMAL
        }

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "normal_candidates count=%d",
            normalCandidates.size
        )

        selecionarSemRepetir(
            candidates = normalCandidates
        )?.also { selecionada ->
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "normal_selected id=%s version=%d views=%d file=%s",
                selecionada.id,
                selecionada.version,
                selecionada.views,
                File(cacheDir, selecionada.fileName).absolutePath
            )
        }?.toPlayback().also { playback ->
            if (playback == null) {
                Timber.tag(REMOTE_SPLASH_TAG).d(
                    "selection_finished result=NONE reason=NO_ELIGIBLE_SPLASH"
                )
            }
        }
    }

    override suspend fun registrarExibicao(splashId: String) {
        withContext(Dispatchers.IO) {
            val agora = Instant.now().toEpochMilli()
            var encontrado = false

            val atualizados = lerCache().map { record ->
                if (record.id == splashId) {
                    encontrado = true

                    val updated = record.copy(
                        views = record.views + 1,
                        lastShownAtEpochMillis = agora
                    )

                    Timber.tag(REMOTE_SPLASH_TAG).d(
                        "view_registered id=%s version=%d previousViews=%d " +
                                "newViews=%d maxViews=%s shownAt=%d",
                        record.id,
                        record.version,
                        record.views,
                        updated.views,
                        record.maxViews,
                        agora
                    )

                    updated
                } else {
                    record
                }
            }

            salvarCache(atualizados)

            if (!encontrado) {
                Timber.tag(REMOTE_SPLASH_TAG).w(
                    "view_registration_failed id=%s reason=ID_NOT_FOUND",
                    splashId
                )
            }
        }
    }

    private fun baixarManifest(manifestUrl: String): RemoteSplashManifest {
        Timber.tag(REMOTE_SPLASH_TAG).d(
            "manifest_download_started url=%s",
            manifestUrl
        )

        val request = Request.Builder()
            .url(manifestUrl)
            .get()
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "manifest_http_response code=%d successful=%s contentLength=%s",
                response.code,
                response.isSuccessful,
                response.body?.contentLength()
            )

            if (!response.isSuccessful) {
                error(textoTecnico("Manifest retornou HTTP ${response.code}."))
            }

            val body = response.body?.string().orEmpty()

            if (body.isBlank()) {
                error(textoTecnico("Manifest de splash vazio."))
            }

            Timber.tag(REMOTE_SPLASH_TAG).d(
                "manifest_download_success bodyLength=%d",
                body.length
            )

            return gson.fromJson(body, RemoteSplashManifest::class.java)
                ?: error(textoTecnico("Manifest de splash inválido."))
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

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "cache_update_started manifestItems=%d acceptedItems=%d existingRecords=%d",
            manifest.items.orEmpty().size,
            itensAtivos.size,
            existentes.size
        )

        for (item in itensAtivos) {
            val id = item.id!!.trim()
            val key = "$id:${item.version}"
            val fileName = "${sanitizeFileName(id)}_${item.version}.mp4"
            val destino = File(cacheDir, fileName)
            val existente = existentes[key]

            Timber.tag(REMOTE_SPLASH_TAG).d(
                "item_processing id=%s version=%d type=%s active=%s priority=%d " +
                        "startsAt=%s endsAt=%s minAppVersion=%s maxAppVersion=%s " +
                        "maxViews=%s cooldownHours=%s fileExists=%s",
                id,
                item.version,
                item.type,
                item.active,
                item.priority,
                item.startsAt,
                item.endsAt,
                item.minAppVersionCode,
                item.maxAppVersionCode,
                item.maxViews,
                item.cooldownHours,
                destino.exists()
            )

            if (!destino.exists()) {
                Timber.tag(REMOTE_SPLASH_TAG).d(
                    "video_download_required id=%s version=%d destination=%s",
                    id,
                    item.version,
                    destino.absolutePath
                )

                baixarEValidarVideo(item, destino)
            } else {
                Timber.tag(REMOTE_SPLASH_TAG).d(
                    "video_cache_hit id=%s version=%d file=%s size=%d",
                    id,
                    item.version,
                    destino.absolutePath,
                    destino.length()
                )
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

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "cache_metadata_saved records=%d file=%s",
            novosRegistros.size,
            metadataFile.absolutePath
        )

        removerArquivosAntigos(novosRegistros.map { it.fileName }.toSet())

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "cache_update_finished records=%d",
            novosRegistros.size
        )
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
        Timber.tag(REMOTE_SPLASH_TAG).d(
            "video_download_started id=%s version=%d url=%s expectedSize=%d " +
                    "expectedSha256=%s destination=%s",
            item.id,
            item.version,
            item.videoUrl,
            item.sizeBytes,
            item.sha256,
            destino.absolutePath
        )

        val tmp = File(cacheDir, "${destino.name}.download")
        tmp.delete()

        val request = Request.Builder()
            .url(item.videoUrl!!)
            .get()
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(textoTecnico("Vídeo ${item.id} retornou HTTP ${response.code}."))
            }

            val body = response.body ?: error(textoTecnico("Vídeo ${item.id} sem corpo."))
            tmp.outputStream().use { output ->
                body.byteStream().use { input ->
                    input.copyTo(output)
                }
            }
        }

        val tamanho = tmp.length()

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "video_download_completed id=%s downloadedSize=%d expectedSize=%d",
            item.id,
            tamanho,
            item.sizeBytes
        )

        if (tamanho != item.sizeBytes) {
            tmp.delete()
            error(textoTecnico("Tamanho inválido para ${item.id}. esperado=${item.sizeBytes} atual=$tamanho"))
        }

        val hash = sha256(tmp)

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "video_hash_calculated id=%s actualSha256=%s expectedSha256=%s",
            item.id,
            hash,
            item.sha256
        )

        if (!hash.equals(item.sha256, ignoreCase = true)) {
            tmp.delete()
            error(textoTecnico("SHA-256 inválido para ${item.id}."))
        }

        if (destino.exists()) {
            destino.delete()
        }

        if (!tmp.renameTo(destino)) {
            tmp.delete()
            error(textoTecnico("Não foi possível mover vídeo validado para cache: ${destino.name}"))
        }

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "video_download_success id=%s version=%d file=%s size=%d",
            item.id,
            item.version,
            destino.absolutePath,
            destino.length()
        )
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

        if (!record.startsAt.isNullOrBlank() && start == null) {
            Timber.tag(REMOTE_SPLASH_TAG).w(
                "item_rejected id=%s reason=INVALID_START_DATE value=%s",
                record.id,
                record.startsAt
            )
            return false
        }

        if (!record.endsAt.isNullOrBlank() && end == null) {
            Timber.tag(REMOTE_SPLASH_TAG).w(
                "item_rejected id=%s reason=INVALID_END_DATE value=%s",
                record.id,
                record.endsAt
            )
            return false
        }

        if (start != null && agora.isBefore(start)) {
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "item_rejected id=%s reason=START_DATE_NOT_REACHED now=%s startsAt=%s",
                record.id,
                agora,
                start
            )
            return false
        }

        if (end != null && agora.isAfter(end)) {
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "item_rejected id=%s reason=END_DATE_EXPIRED now=%s endsAt=%s",
                record.id,
                agora,
                end
            )
            return false
        }

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "window_eligible id=%s now=%s startsAt=%s endsAt=%s",
            record.id,
            agora,
            start,
            end
        )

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

        if (record.views >= maxViews) {
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "item_rejected id=%s reason=MAX_VIEWS_REACHED views=%d maxViews=%d",
                record.id,
                record.views,
                maxViews
            )
            return false
        }

        val cooldownHours =
            record.cooldownHours ?: DEFAULT_MANDATORY_COOLDOWN_HOURS

        val lastShown = record.lastShownAtEpochMillis

        if (lastShown == null) {
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "mandatory_campaign_eligible id=%s reason=NEVER_SHOWN " +
                        "views=%d maxViews=%d cooldownHours=%d",
                record.id,
                record.views,
                maxViews,
                cooldownHours
            )
            return true
        }

        val lastShownInstant = Instant.ofEpochMilli(lastShown)
        val nextAllowed = lastShownInstant
            .plusSeconds(cooldownHours * 60L * 60L)

        if (agora.isBefore(nextAllowed)) {
            Timber.tag(REMOTE_SPLASH_TAG).d(
                "item_rejected id=%s reason=COOLDOWN_ACTIVE now=%s " +
                        "lastShown=%s nextAllowed=%s cooldownHours=%d",
                record.id,
                agora,
                lastShownInstant,
                nextAllowed,
                cooldownHours
            )
            return false
        }

        Timber.tag(REMOTE_SPLASH_TAG).d(
            "mandatory_campaign_eligible id=%s reason=LIMITS_OK " +
                    "views=%d maxViews=%d lastShown=%s cooldownHours=%d",
            record.id,
            record.views,
            maxViews,
            lastShownInstant,
            cooldownHours
        )

        return true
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
        private const val REMOTE_SPLASH_TAG = "REMOTE_SPLASH_FLOW"

        private const val CACHE_DIR_NAME = "remote_splashes"
        private const val METADATA_FILE_NAME = "metadata.json"

        private const val MAX_VIDEO_BYTES = 8L * 1024L * 1024L
        private const val MIN_DURATION_MS = 1_000L
        private const val MAX_DURATION_MS = 10_000L

        private const val DEFAULT_MANDATORY_MAX_VIEWS = 3
        private const val DEFAULT_MANDATORY_COOLDOWN_HOURS = 48L
    }
}
