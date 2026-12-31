package br.com.tlmacedo.meuponto.data.local.datastore.update

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.update.AppUpdateSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appUpdateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "meuponto_app_update"
)

data class MeuPontoAppUpdateState(
    val updateAvailable: Boolean = false,
    val availableVersionCode: Int? = null,
    val availableVersionName: String? = null,
    val checkedAtMillis: Long = 0L,
    val alertShownVersionCode: Int? = null,
    /** Rótulo da fonte da última verificação (ex: "Play Store", "Firebase Remote Config", "Erro na verificação"). */
    val lastCheckSourceLabel: String? = null,
    /** Código de versão detectado na última verificação (null se a verificação falhou). */
    val lastCheckVersionCode: Int? = null,
    /** Nome de versão detectado na última verificação. */
    val lastCheckVersionName: String? = null
) {
    val deveMostrarAlerta: Boolean
        get() = updateAvailable &&
                availableVersionCode != null &&
                availableVersionCode > BuildConfig.VERSION_CODE &&
                alertShownVersionCode != availableVersionCode
}

@Singleton
class AppUpdateDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val UPDATE_AVAILABLE          = booleanPreferencesKey("update_available")
        val AVAILABLE_VERSION_CODE    = intPreferencesKey("available_version_code")
        val AVAILABLE_VERSION_NAME    = stringPreferencesKey("available_version_name")
        val CHECKED_AT_MILLIS         = longPreferencesKey("checked_at_millis")
        val ALERT_SHOWN_VERSION_CODE  = intPreferencesKey("alert_shown_version_code")
        // Contexto completo da última verificação (persiste mesmo em caso de erro)
        val LAST_CHECK_SOURCE_LABEL   = stringPreferencesKey("last_check_source_label")
        val LAST_CHECK_VERSION_CODE   = intPreferencesKey("last_check_version_code")
        val LAST_CHECK_VERSION_NAME   = stringPreferencesKey("last_check_version_name")
    }

    val state: Flow<MeuPontoAppUpdateState> = context.appUpdateDataStore.data.map { prefs ->
        MeuPontoAppUpdateState(
            updateAvailable      = prefs[Keys.UPDATE_AVAILABLE] ?: false,
            availableVersionCode = prefs[Keys.AVAILABLE_VERSION_CODE],
            availableVersionName = prefs[Keys.AVAILABLE_VERSION_NAME],
            checkedAtMillis      = prefs[Keys.CHECKED_AT_MILLIS] ?: 0L,
            alertShownVersionCode = prefs[Keys.ALERT_SHOWN_VERSION_CODE],
            lastCheckSourceLabel  = prefs[Keys.LAST_CHECK_SOURCE_LABEL],
            lastCheckVersionCode  = prefs[Keys.LAST_CHECK_VERSION_CODE],
            lastCheckVersionName  = prefs[Keys.LAST_CHECK_VERSION_NAME]
        )
    }

    /**
     * Persiste o contexto da última verificação independentemente do resultado.
     * Deve ser chamado em TODOS os caminhos: sucesso, sem update e erro.
     * Garante que [checkedAtMillis] e o rótulo da fonte fiquem sempre atualizados.
     */
    suspend fun salvarResultadoVerificacao(
        sourceLabel: String,
        checkedVersionCode: Int? = null,
        checkedVersionName: String? = null
    ) {
        context.appUpdateDataStore.edit { prefs ->
            prefs[Keys.CHECKED_AT_MILLIS] = System.currentTimeMillis()
            prefs[Keys.LAST_CHECK_SOURCE_LABEL] = sourceLabel
            if (checkedVersionCode != null) {
                prefs[Keys.LAST_CHECK_VERSION_CODE] = checkedVersionCode
                prefs[Keys.LAST_CHECK_VERSION_NAME] =
                    checkedVersionName?.takeIf { it.isNotBlank() } ?: "versão $checkedVersionCode"
            } else {
                prefs.remove(Keys.LAST_CHECK_VERSION_CODE)
                prefs.remove(Keys.LAST_CHECK_VERSION_NAME)
            }
        }
    }

    suspend fun salvarAtualizacaoDisponivel(
        versionCode: Int,
        versionName: String?,
        sourceLabel: String = AppUpdateSource.PLAY_STORE.rotuloGravado
    ) {
        context.appUpdateDataStore.edit { prefs ->
            prefs[Keys.UPDATE_AVAILABLE]       = true
            prefs[Keys.AVAILABLE_VERSION_CODE] = versionCode
            prefs[Keys.AVAILABLE_VERSION_NAME] = versionName ?: "versão $versionCode"
            prefs[Keys.CHECKED_AT_MILLIS]      = System.currentTimeMillis()
            prefs[Keys.LAST_CHECK_SOURCE_LABEL]  = sourceLabel
            prefs[Keys.LAST_CHECK_VERSION_CODE]  = versionCode
            prefs[Keys.LAST_CHECK_VERSION_NAME]  = versionName ?: "versão $versionCode"
        }
    }

    suspend fun salvarSemAtualizacaoDisponivel(
        sourceLabel: String = AppUpdateSource.PLAY_STORE.rotuloGravado,
        checkedVersionCode: Int? = null,
        checkedVersionName: String? = null
    ) {
        context.appUpdateDataStore.edit { prefs ->
            prefs[Keys.UPDATE_AVAILABLE] = false
            prefs.remove(Keys.AVAILABLE_VERSION_CODE)
            prefs.remove(Keys.AVAILABLE_VERSION_NAME)
            prefs[Keys.CHECKED_AT_MILLIS] = System.currentTimeMillis()
            prefs[Keys.LAST_CHECK_SOURCE_LABEL] = sourceLabel
            if (checkedVersionCode != null) {
                prefs[Keys.LAST_CHECK_VERSION_CODE] = checkedVersionCode
                prefs[Keys.LAST_CHECK_VERSION_NAME] =
                    checkedVersionName?.takeIf { it.isNotBlank() } ?: "versão $checkedVersionCode"
            } else {
                prefs.remove(Keys.LAST_CHECK_VERSION_CODE)
                prefs.remove(Keys.LAST_CHECK_VERSION_NAME)
            }
        }
    }

    suspend fun marcarAlertaExibido(versionCode: Int) {
        context.appUpdateDataStore.edit { prefs ->
            prefs[Keys.ALERT_SHOWN_VERSION_CODE] = versionCode
        }
    }

    suspend fun snapshot(): MeuPontoAppUpdateState = state.first()
}
