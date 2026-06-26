package br.com.tlmacedo.meuponto.domain.model.splash

/**
 * Tipos de splash remota aceitos pelo app.
 *
 * NORMAL respeita a escolha do usuário em Configurações Gerais > Aparência.
 * MANDATORY é campanha obrigatória e pode ignorar essa escolha, mas ainda deve
 * respeitar limites de visualização e cooldown para não incomodar o usuário.
 */
enum class RemoteSplashType {
    NORMAL,
    MANDATORY;

    companion object {
        fun from(value: String?): RemoteSplashType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

/**
 * Manifesto público hospedado no Cloudflare Pages.
 *
 * O manifesto apenas descreve mídia estática. O app nunca executa código remoto.
 */
data class RemoteSplashManifest(
    val schemaVersion: Int = 1,
    val updatedAt: String? = null,
    val items: List<RemoteSplashManifestItem>? = emptyList()
)

data class RemoteSplashManifestItem(
    val id: String? = null,
    val version: Int = 1,
    val type: String? = null,
    val active: Boolean = false,
    val priority: Int = 0,
    val minAppVersionCode: Int? = null,
    val maxAppVersionCode: Int? = null,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val videoUrl: String? = null,
    val sha256: String? = null,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val maxViews: Int? = null,
    val cooldownHours: Long? = null
)

/**
 * Registro local de vídeo remoto já baixado e validado.
 */
data class CachedRemoteSplashRecord(
    val id: String,
    val version: Int,
    val type: RemoteSplashType,
    val active: Boolean,
    val priority: Int,
    val minAppVersionCode: Int?,
    val maxAppVersionCode: Int?,
    val startsAt: String?,
    val endsAt: String?,
    val fileName: String,
    val sha256: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val maxViews: Int?,
    val cooldownHours: Long?,
    val views: Int = 0,
    val lastShownAtEpochMillis: Long? = null
)

data class RemoteSplashPlayback(
    val id: String,
    val type: RemoteSplashType,
    val filePath: String,
    val durationMs: Long
)
