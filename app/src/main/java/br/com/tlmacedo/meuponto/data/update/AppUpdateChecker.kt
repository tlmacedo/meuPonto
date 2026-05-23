package br.com.tlmacedo.meuponto.data.update

import br.com.tlmacedo.meuponto.BuildConfig
import com.google.android.gms.tasks.Task
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class AppUpdateCheckResult(
    val updateAvailable: Boolean,
    val availableVersionCode: Int? = null,
    val availableVersionName: String? = null
)

/**
 * Fonte remota de versão nova do app.
 *
 * Remote Config é usado como fonte de verdade para a checagem em background,
 * porque o WorkManager não deve depender da Play Store para abrir UI ou iniciar
 * fluxo interativo enquanto o app está fora de primeiro plano.
 *
 * Parâmetros esperados no Firebase Remote Config:
 * - latest_version_code: Number
 * - latest_version_name: String
 */
@Singleton
class AppUpdateChecker @Inject constructor() {

    suspend fun verificarAtualizacaoDisponivel(): AppUpdateCheckResult {
        return try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()

            remoteConfig.setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(
                        if (BuildConfig.DEBUG) 0L else REMOTE_CONFIG_MIN_FETCH_INTERVAL_SECONDS
                    )
                    .build()
            ).awaitOrNull()

            remoteConfig.setDefaultsAsync(
                mapOf(
                    KEY_LATEST_VERSION_CODE to BuildConfig.VERSION_CODE.toLong(),
                    KEY_LATEST_VERSION_NAME to BuildConfig.VERSION_NAME
                )
            ).awaitOrNull()

            remoteConfig.fetchAndActivate().awaitOrNull()

            val latestVersionCode = remoteConfig.getLong(KEY_LATEST_VERSION_CODE).toInt()
            val latestVersionName = remoteConfig.getString(KEY_LATEST_VERSION_NAME)
                .takeIf { it.isNotBlank() }
                ?: "versão $latestVersionCode"

            val updateAvailable = latestVersionCode > BuildConfig.VERSION_CODE

            AppUpdateCheckResult(
                updateAvailable = updateAvailable,
                availableVersionCode = latestVersionCode.takeIf { updateAvailable },
                availableVersionName = latestVersionName.takeIf { updateAvailable }
            )
        } catch (erro: Exception) {
            Timber.w(erro, "Falha ao verificar atualização via Firebase Remote Config")
            AppUpdateCheckResult(updateAvailable = false)
        }
    }

    private companion object {
        const val KEY_LATEST_VERSION_CODE = "latest_version_code"
        const val KEY_LATEST_VERSION_NAME = "latest_version_name"
        const val REMOTE_CONFIG_MIN_FETCH_INTERVAL_SECONDS = 6 * 60 * 60L
    }
}

private suspend fun <T> Task<T>.awaitOrNull(): T? =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result)
        }
        addOnFailureListener {
            if (continuation.isActive) continuation.resume(null)
        }
        addOnCanceledListener {
            if (continuation.isActive) continuation.resume(null)
        }
    }
