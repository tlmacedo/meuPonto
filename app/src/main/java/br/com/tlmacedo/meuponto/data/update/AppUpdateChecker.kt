package br.com.tlmacedo.meuponto.data.update

import android.content.Context
import android.util.Log
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

private const val UPDATE_LOG_TAG = "MeuPontoUpdate"

/**
 * De onde veio o resultado da verificação.
 *
 * @property rotuloGravado Texto GRAVADO no DataStore de atualização ([br.com.tlmacedo.meuponto.data.local.datastore.update.AppUpdateDataStore]),
 * em português fixo; a tela mostra o que está gravado. Fonte única do worker e da tela (C-88): não muda de valor
 * nem vira recurso até o plano dos textos gravados.
 */
enum class AppUpdateSource(val rotuloGravado: String) {
    PLAY_STORE("Play Store"),
    REMOTE_CONFIG("Firebase Remote Config"),
    ERROR("Erro na verificação")
}

data class AppUpdateCheckResult(
    val updateAvailable: Boolean,
    val availableVersionCode: Int? = null,
    val availableVersionName: String? = null,
    val checkedVersionCode: Int? = null,
    val checkedVersionName: String? = null,
    val source: AppUpdateSource = AppUpdateSource.PLAY_STORE,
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

        // Só as duas frases genéricas abaixo chegam à tela (diálogo de Atualização de software). As mensagens
        // por fonte (Play Store, Remote Config) têm fetchSucceeded = false e nunca passam deste `when`: servem
        // de sinal de erro e de log, por isso estão em textoTecnico.
        return when {
            remoteResult.updateAvailable -> remoteResult
            remoteResult.fetchSucceeded  -> remoteResult
            playResult.fetchSucceeded    -> playResult
            playResult.errorMessage != null && remoteResult.errorMessage != null ->
                AppUpdateCheckResult(
                    updateAvailable = false,
                    source = AppUpdateSource.ERROR,
                    errorMessage = context.getString(R.string.dom_tecnicos_atualizacao_verificacao_falhou)
                )
            else ->
                AppUpdateCheckResult(
                    updateAvailable = false,
                    source = AppUpdateSource.ERROR,
                    errorMessage = context.getString(R.string.dom_tecnicos_atualizacao_sem_informacoes)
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
                val message = textoTecnico("A Play Store não retornou informações de atualização.")
                Timber.w("$UPDATE_LOG_TAG $message")
                Log.w(UPDATE_LOG_TAG, message)

                return AppUpdateCheckResult(
                    updateAvailable = false,
                    source = AppUpdateSource.PLAY_STORE,
                    errorMessage = message
                )
            }

            val remoteVersionCode = appUpdateInfo.availableVersionCode()
            val availability      = appUpdateInfo.updateAvailability()
            val updateAvailable   = availability == UpdateAvailability.UPDATE_AVAILABLE &&
                    remoteVersionCode > BuildConfig.VERSION_CODE

            val log = textoTecnico(
                "PlayStore: local=${BuildConfig.VERSION_CODE}/${BuildConfig.VERSION_NAME}," +
                    " remoto=$remoteVersionCode, availability=$availability, update=$updateAvailable"
            )
            Timber.i("$UPDATE_LOG_TAG $log")
            Log.i(UPDATE_LOG_TAG, log)

            AppUpdateCheckResult(
                updateAvailable      = updateAvailable,
                availableVersionCode = remoteVersionCode.takeIf { updateAvailable },
                availableVersionName = remoteVersionCode.takeIf { updateAvailable }?.let { "versão $it" },
                checkedVersionCode   = remoteVersionCode,
                checkedVersionName   = "versão $remoteVersionCode",
                source               = AppUpdateSource.PLAY_STORE,
                fetchSucceeded       = true
            )
        } catch (erro: Exception) {
            val message = textoTecnico("Falha ao consultar a Play Store: ${erro.localizedMessage ?: "erro desconhecido"}")
            Timber.w(erro, "$UPDATE_LOG_TAG falha Play Store")
            Log.w(UPDATE_LOG_TAG, message)

            AppUpdateCheckResult(
                updateAvailable = false,
                source          = AppUpdateSource.PLAY_STORE,
                errorMessage    = message
            )
        }
    }

    private suspend fun verificarPeloRemoteConfig(): AppUpdateCheckResult {
        return try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()

            val settingsOk = remoteConfig.setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(0L)
                    .build()
            ).awaitSuccess()

            if (!settingsOk) {
                val message = textoTecnico("Não foi possível preparar o Firebase Remote Config.")
                Timber.w("$UPDATE_LOG_TAG $message")
                return AppUpdateCheckResult(
                    updateAvailable = false,
                    source          = AppUpdateSource.REMOTE_CONFIG,
                    errorMessage    = message
                )
            }

            remoteConfig.setDefaultsAsync(
                mapOf(
                    KEY_LATEST_VERSION_CODE to BuildConfig.VERSION_CODE.toLong(),
                    KEY_LATEST_VERSION_NAME to BuildConfig.VERSION_NAME
                )
            ).awaitSuccess()

            val fetchOk   = remoteConfig.fetch(0L).awaitSuccess()
            val activated = remoteConfig.activate().awaitResultOrNull()

            val codeValue  = remoteConfig.getValue(KEY_LATEST_VERSION_CODE)
            val nameValue  = remoteConfig.getValue(KEY_LATEST_VERSION_NAME)

            val latestCode = codeValue.asLong().toInt()
            val latestName = nameValue.asString().takeIf { it.isNotBlank() } ?: "versão $latestCode"
            val updateAvailable = latestCode > BuildConfig.VERSION_CODE

            val log = textoTecnico(
                "RemoteConfig: local=${BuildConfig.VERSION_CODE}/${BuildConfig.VERSION_NAME}," +
                    " remoto=$latestCode/$latestName, fetchOk=$fetchOk, activated=$activated, update=$updateAvailable"
            )
            Timber.i("$UPDATE_LOG_TAG $log")
            Log.i(UPDATE_LOG_TAG, log)

            AppUpdateCheckResult(
                updateAvailable      = updateAvailable,
                availableVersionCode = latestCode.takeIf { updateAvailable },
                availableVersionName = latestName.takeIf { updateAvailable },
                checkedVersionCode   = latestCode,
                checkedVersionName   = latestName,
                source               = AppUpdateSource.REMOTE_CONFIG,
                fetchSucceeded       = fetchOk || activated != null
            )
        } catch (erro: Exception) {
            val message = textoTecnico(
                "Falha ao verificar atualização no Remote Config: ${erro.localizedMessage ?: "erro desconhecido"}"
            )
            Timber.w(erro, "$UPDATE_LOG_TAG falha Remote Config")
            Log.w(UPDATE_LOG_TAG, message)

            AppUpdateCheckResult(
                updateAvailable = false,
                source          = AppUpdateSource.REMOTE_CONFIG,
                errorMessage    = message
            )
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
        addOnSuccessListener { if (continuation.isActive) continuation.resume(true) }
        addOnFailureListener { if (continuation.isActive) continuation.resume(false) }
        addOnCanceledListener { if (continuation.isActive) continuation.resume(false) }
    }
