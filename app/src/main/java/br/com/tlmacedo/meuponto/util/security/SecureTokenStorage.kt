// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/security/SecureTokenStorage.kt
package br.com.tlmacedo.meuponto.util.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureTokenStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val KEY_DROPBOX_ACCESS = "dropbox_access_token"
        const val KEY_DROPBOX_REFRESH = "dropbox_refresh_token"
        const val KEY_ONEDRIVE_ACCESS = "onedrive_access_token"
        const val KEY_ONEDRIVE_REFRESH = "onedrive_refresh_token"
        const val KEY_GOOGLE_DRIVE_ACCESS = "google_drive_access_token"
        const val KEY_GOOGLE_DRIVE_REFRESH = "google_drive_refresh_token"
        private const val PREFS_NAME = "meuponto_secure_tokens"
    }

    // Emite Unit sempre que um token muda, permitindo que flows externos reajam.
    private val _updates = MutableSharedFlow<Unit>(replay = 1).also { it.tryEmit(Unit) }
    val updates: Flow<Unit> = _updates

    private val prefs: SharedPreferences by lazy { createPrefs() }

    private fun createPrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return try {
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // KeyStore corrompido (ex: após wipe parcial do dispositivo): recria do zero.
            Timber.w(e, "SecureTokenStorage: KeyStore inválido, recriando preferências seguras")
            context.deleteSharedPreferences(PREFS_NAME)
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }
    }

    fun getToken(key: String): String? = prefs.getString(key, null)?.takeIf { it.isNotBlank() }

    fun setToken(key: String, value: String?) {
        if (value.isNullOrBlank()) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, value).apply()
        }
        _updates.tryEmit(Unit)
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _updates.tryEmit(Unit)
    }

    /** Exclusão de conta: grava na hora e lança [IOException] se não conseguir. */
    fun limparParaExclusaoConta() {
        if (!prefs.edit().clear().commit()) throw IOException("tokens_nao_apagados")
        _updates.tryEmit(Unit)
    }
}
