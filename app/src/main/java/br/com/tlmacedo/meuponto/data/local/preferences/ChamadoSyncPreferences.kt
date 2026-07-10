// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/preferences/ChamadoSyncPreferences.kt
package br.com.tlmacedo.meuponto.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import br.com.tlmacedo.meuponto.util.security.SecureTokenStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Estado local da sincronização de chamados:
 * - installationId: identidade estável da instalação (codigo_dispositivo no backend).
 * - cursor: último id de sync_event aplicado.
 * - bootstrapConcluido: se os chamados legados já foram enviados.
 * Tokens JWT do device ficam no SecureTokenStorage (EncryptedSharedPreferences).
 */
@Singleton
class ChamadoSyncPreferences @Inject constructor(
    @ApplicationContext context: Context,
    private val secureTokenStorage: SecureTokenStorage,
) {
    companion object {
        private const val PREFS_NAME = "chamado_sync_prefs"
        private const val KEY_INSTALLATION_ID = "installation_id"
        private const val KEY_SYNC_CURSOR = "sync_cursor"
        private const val KEY_BOOTSTRAP_CONCLUIDO = "bootstrap_concluido"
        private const val KEY_RESYNC_COMPLETO_VERSION = "resync_completo_version"

        const val KEY_CHAMADO_ACCESS_TOKEN = "chamado_access_token"
        const val KEY_CHAMADO_REFRESH_TOKEN = "chamado_refresh_token"
        const val KEY_CHAMADO_DISPOSITIVO_ID = "chamado_dispositivo_id"
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** UUID gerado uma única vez por instalação; nunca muda. */
    val installationId: String
        get() = prefs.getString(KEY_INSTALLATION_ID, null) ?: synchronized(this) {
            prefs.getString(KEY_INSTALLATION_ID, null) ?: UUID.randomUUID().toString().also {
                prefs.edit().putString(KEY_INSTALLATION_ID, it).apply()
            }
        }

    var syncCursor: Long
        get() = prefs.getLong(KEY_SYNC_CURSOR, 0L)
        set(value) = prefs.edit().putLong(KEY_SYNC_CURSOR, value).apply()

    var bootstrapConcluido: Boolean
        get() = prefs.getBoolean(KEY_BOOTSTRAP_CONCLUIDO, false)
        set(value) = prefs.edit().putBoolean(KEY_BOOTSTRAP_CONCLUIDO, value).apply()

    var resyncCompletoVersion: Int
        get() = prefs.getInt(KEY_RESYNC_COMPLETO_VERSION, 0)
        set(value) = prefs.edit().putInt(KEY_RESYNC_COMPLETO_VERSION, value).apply()

    var accessToken: String?
        get() = secureTokenStorage.getToken(KEY_CHAMADO_ACCESS_TOKEN)
        set(value) = secureTokenStorage.setToken(KEY_CHAMADO_ACCESS_TOKEN, value)

    var refreshToken: String?
        get() = secureTokenStorage.getToken(KEY_CHAMADO_REFRESH_TOKEN)
        set(value) = secureTokenStorage.setToken(KEY_CHAMADO_REFRESH_TOKEN, value)

    /** UUID do dispositivo no backend (retornado pelo registrar). */
    var dispositivoId: String?
        get() = secureTokenStorage.getToken(KEY_CHAMADO_DISPOSITIVO_ID)
        set(value) = secureTokenStorage.setToken(KEY_CHAMADO_DISPOSITIVO_ID, value)

    val possuiTokens: Boolean
        get() = !accessToken.isNullOrBlank() && !refreshToken.isNullOrBlank() && !dispositivoId.isNullOrBlank()

    fun limparTokens() {
        accessToken = null
        refreshToken = null
        dispositivoId = null
    }

    /**
     * Volta o estado de sincronização à estaca zero (cursor, bootstrap, tokens),
     * preservando o installationId. Usado pelo receiver de debug para re-testar
     * o sync completo contra um backend recém-zerado.
     */
    fun resetarEstadoSync() {
        syncCursor = 0L
        bootstrapConcluido = false
        resyncCompletoVersion = 0
        limparTokens()
    }
}
