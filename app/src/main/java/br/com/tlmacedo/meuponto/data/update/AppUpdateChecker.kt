package br.com.tlmacedo.meuponto.data.update

import android.content.Context
import android.util.Log
import br.com.tlmacedo.meuponto.BuildConfig
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

private const val UPDATE_LOG_TAG = "MeuPontoUpdate"

enum class AppUpdateSource {
    PLAY_STORE,
    REMOTE_CONFIG,
    DEFAULT,
    ERROR
}

data class AppUpdateCheckResult(
    val updateAvailable: Boolean,
    val availableVersionCode: Int? = null,
    val availableVersionName: String? = null,
    val checkedVersionCode: Int? = null,
    val checkedVersionName: String? = null,
    val source: AppUpdateSource = AppUpdateSource.DEFAULT,
    val fetchSucceeded: Boolean = false,
    val errorMessage: String? = null
)

@Singleton
class AppUpdateChecker @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun verificarAtualizacaoDisponivel(): AppUpdateCheckResult {
        val playResult = verificarPelaPlayStore()

        if (playResult.updateAvailable) {
            return playResult
        }

        val remoteResult = verificarPeloRemoteConfig()

        return when {
            remoteResult.updateAvailable -> remoteResult
            remoteResult.fetchSucceeded -> remoteResult
            playResult.fetchSucceeded -> playResult
            playResult.errorMessage != null && remoteResult.errorMessage != null ->
                AppUpdateCheckResult(
                    updateAvailable = false,
                    source = AppUpdateSource.ERROR,
                    errorMessage = "Não foi possível verificar atualizações. Verifique sua conexão ou abra a Play Store diretamente."
                )
            else ->
                AppUpdateCheckResult(
                    updateAvailable = false,
                    source = AppUpdateSource.ERROR,
                    errorMessage = "Não foi possível obter informações de atualização."
                )
        }
    }

    private suspend fun verificarPelaPlayStore(): AppUpdateCheckResult {
        return try {
            val appUpdateInfo = AppUpdateManagerFactory
                .create(context)
                .appUpdateInfo
                .awaitResultOrNull()

            if (appUpdateInfo == null) {
                val message = "A Play Store não retornou informações de atualização."
                Timber.w("MeuPontoUpdate $message")
                Log.w(UPDATE_LOG_TAG, message)

                return AppUpdateCheckResult(
                    updateAvailable = false,
                    source = AppUpdateSource.PLAY_STORE,
                    errorMessage = message
                )
            }

            val remoteVersionCode = appUpdateInfo.availableVersionCode()
            val availability = appUpdateInfo.updateAvailability()
            val updateAvailable =
                availability == UpdateAvailability.UPDATE_AVAILABLE &&
                        remoteVersionCode > BuildConfig.VERSION_CODE

            val log =
                "PlayStore: local=${BuildConfig.VERSION_CODE}/${BuildConfig.VERSION_NAME}, remoto=$remoteVersionCode, availability=$availability, update=$updateAvailable"
            Timber.i("MeuPontoUpdate $log")
            Log.i(UPDATE_LOG_TAG, log)

            AppUpdateCheckResult(
                updateAvailable = updateAvailable,
                availableVersionCode = remoteVersionCode.takeIf { updateAvailable },
                availableVersionName = remoteVersionCode.takeIf { updateAvailable }
                    ?.let { "versão $it" },
                checkedVersionCode = remoteVersionCode,
                checkedVersionName = "versão $remoteVersionCode",
                source = AppUpdateSource.PLAY_STORE,
                fetchSucceeded = true
            )
        } catch (erro: Exception) {
            val message =
                "Falha ao consultar a Play Store: ${erro.localizedMessage ?: "erro desconhecido"}"
            Timber.w(erro, "MeuPontoUpdate falha Play Store")
            Log.w(UPDATE_LOG_TAG, message)

            AppUpdateCheckResult(
                updateAvailable = false,
                source = AppUpdateSource.PLAY_STORE,
                errorMessage = message
            )
        }
    }

    private suspend fun verificarPeloRemoteConfig(): AppUpdateCheckResult {
        return try {
            val firebaseApp = FirebaseApp.getInstance()
            val options = firebaseApp.options

            Log.i(
                UPDATE_LOG_TAG,
                "FirebaseApp: projectId=${options.projectId}, appId=${options.applicationId}, package=${context.packageName}"
            )

            val remoteConfig = FirebaseRemoteConfig.getInstance()

            val settingsOk = remoteConfig.setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(0L)
                    .build()
            ).awaitSuccess()

            if (!settingsOk) {
                val message = "Não foi possível preparar o Firebase Remote Config."
                Timber.w("MeuPontoUpdate $message")
                Log.w(UPDATE_LOG_TAG, message)

                return AppUpdateCheckResult(
                    updateAvailable = false,
                    source = AppUpdateSource.REMOTE_CONFIG,
                    errorMessage = message
                )
            }

            val defaultsOk = remoteConfig.setDefaultsAsync(
                mapOf(
                    KEY_LATEST_VERSION_CODE to BuildConfig.VERSION_CODE.toLong(),
                    KEY_LATEST_VERSION_NAME to BuildConfig.VERSION_NAME
                )
            ).awaitSuccess()

            if (!defaultsOk) {
                val message =
                    "Não foi possível carregar os valores padrão do Firebase Remote Config."
                Timber.w("MeuPontoUpdate $message")
                Log.w(UPDATE_LOG_TAG, message)

                return AppUpdateCheckResult(
                    updateAvailable = false,
                    source = AppUpdateSource.REMOTE_CONFIG,
                    errorMessage = message
                )
            }

            val fetchOk = remoteConfig.fetch(0L).awaitSuccess()
            val activated = remoteConfig.activate().awaitResultOrNull()

            val latestVersionCodeValue = remoteConfig.getValue(KEY_LATEST_VERSION_CODE)
            val latestVersionNameValue = remoteConfig.getValue(KEY_LATEST_VERSION_NAME)

            val latestVersionCode = latestVersionCodeValue.asLong().toInt()
            val latestVersionName = latestVersionNameValue.asString()
                .takeIf { it.isNotBlank() }
                ?: "versão $latestVersionCode"

            val codeSource = remoteConfigSourceName(latestVersionCodeValue.source)
            val nameSource = remoteConfigSourceName(latestVersionNameValue.source)

            val updateAvailable = latestVersionCode > BuildConfig.VERSION_CODE

            val log =
                "RemoteConfig: local=${BuildConfig.VERSION_CODE}/${BuildConfig.VERSION_NAME}, remoto=$latestVersionCode/$latestVersionName, fetchOk=$fetchOk, activated=$activated, codeSource=$codeSource, nameSource=$nameSource, update=$updateAvailable"
            Timber.i("MeuPontoUpdate $log")
            Log.i(UPDATE_LOG_TAG, log)

            AppUpdateCheckResult(
                updateAvailable = updateAvailable,
                availableVersionCode = latestVersionCode.takeIf { updateAvailable },
                availableVersionName = latestVersionName.takeIf { updateAvailable },
                checkedVersionCode = latestVersionCode,
                checkedVersionName = latestVersionName,
                source = AppUpdateSource.REMOTE_CONFIG,
                fetchSucceeded = fetchOk || activated != null
            )
        } catch (erro: Exception) {
            val message =
                "Falha ao verificar atualização no Remote Config: ${erro.localizedMessage ?: "erro desconhecido"}"
            Timber.w(erro, "MeuPontoUpdate falha Remote Config")
            Log.w(UPDATE_LOG_TAG, message)

            AppUpdateCheckResult(
                updateAvailable = false,
                source = AppUpdateSource.REMOTE_CONFIG,
                errorMessage = message
            )
        }
    }

    private fun remoteConfigSourceName(source: Int): String {
        return when (source) {
            FirebaseRemoteConfig.VALUE_SOURCE_REMOTE -> "REMOTE"
            FirebaseRemoteConfig.VALUE_SOURCE_DEFAULT -> "DEFAULT"
            FirebaseRemoteConfig.VALUE_SOURCE_STATIC -> "STATIC"
            else -> "UNKNOWN($source)"
        }
    }

    private companion object {
        const val KEY_LATEST_VERSION_CODE = "latest_version_code"
        const val KEY_LATEST_VERSION_NAME = "latest_version_name"
    }
}

private suspend fun <T> Task<T>.awaitResultOrNull(): T? =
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

private suspend fun Task<Void>.awaitSuccess(): Boolean =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener {
            if (continuation.isActive) continuation.resume(true)
        }
        addOnFailureListener {
            if (continuation.isActive) continuation.resume(false)
        }
        addOnCanceledListener {
            if (continuation.isActive) continuation.resume(false)
        }
    }
