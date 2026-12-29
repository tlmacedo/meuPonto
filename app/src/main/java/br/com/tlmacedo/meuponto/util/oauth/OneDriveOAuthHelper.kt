// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/oauth/OneDriveOAuthHelper.kt
package br.com.tlmacedo.meuponto.util.oauth

import android.net.Uri
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.auth.TextoAuth
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val LOG_TAG = "MeuPontoBackupNuvem"

data class OneDriveToken(
    val accessToken: String,
    val refreshToken: String?,
    val expiresIn: Long
)

@Singleton
class OneDriveOAuthHelper @Inject constructor(okHttpClient: OkHttpClient) {

    // O cliente padrão tem read/write timeout de 120s, pensado para upload/download de
    // backup. Para o login isso é tempo demais: se a rota até o servidor da Microsoft
    // estiver com problema, é melhor falhar rápido (e deixar o WorkManager tentar de
    // novo) do que travar a tela por minutos. callTimeout limita o tempo total da
    // chamada (DNS+conexão+TLS+resposta), diferente de connect/read/write isolados.
    private val okHttpClient: OkHttpClient =
        okHttpClient.newBuilder().callTimeout(20, TimeUnit.SECONDS).build()

    companion object {
        const val REDIRECT_URI = "meuponto://onedrive-auth"
        private const val AUTH_BASE_URL =
            "https://login.microsoftonline.com/common/oauth2/v2.0/authorize"
        private const val TOKEN_URL =
            "https://login.microsoftonline.com/common/oauth2/v2.0/token"
        // Não é `const`: a marca de texto técnico é uma função (plano C-88, seção 4, item 12).
        private val SCOPES =
            textoTecnico("Files.ReadWrite offline_access User.Read")
    }

    fun buildAuthUrl(codeChallenge: String, state: String): String {
        val clientId = requireClientId()
        return Uri.parse(AUTH_BASE_URL).buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", SCOPES)
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("state", state)
            .build()
            .toString()
    }

    fun exchangeCodeForToken(code: String, codeVerifier: String): OneDriveToken {
        val clientId = requireClientId()
        Timber.tag(LOG_TAG).i(
            "evento=backup_nuvem_oauth_exchange_inicio provider=ONEDRIVE codeVerifierPresente=%s codeVerifierLen=%d",
            codeVerifier.isNotBlank().toString(), codeVerifier.length
        )
        val body = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("client_id", clientId)
            .add("code", code)
            .add("redirect_uri", REDIRECT_URI)
            .add("code_verifier", codeVerifier)
            .add("scope", SCOPES)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val responseBody = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            Timber.tag(LOG_TAG).e(
                "evento=backup_nuvem_oauth_exchange_falha provider=ONEDRIVE httpStatus=%d corpo=%s",
                response.code, responseBody.take(500)
            )
            // Texto do servidor segue cru, na mesma exceção de antes; sem ele, a frase do app com o código HTTP.
            val doServidor = extractErrorMessage(responseBody, fallback = "")
            if (doServidor.isBlank()) throw FalhaDominio(TextoAuth.ONEDRIVE_OAUTH_FALHOU.texto(response.code))
            throw IllegalStateException(doServidor)
        }
        val json = JSONObject(responseBody)
        Timber.tag(LOG_TAG).i("evento=backup_nuvem_oauth_exchange_sucesso provider=ONEDRIVE")

        return OneDriveToken(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token").ifEmpty { null },
            expiresIn = json.optLong("expires_in", 3600)
        )
    }

    fun refreshAccessToken(refreshToken: String): OneDriveToken {
        val clientId = requireClientId()
        val body = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("client_id", clientId)
            .add("refresh_token", refreshToken)
            .add("scope", SCOPES)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val responseBody = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            Timber.tag(LOG_TAG).e(
                "evento=backup_nuvem_oauth_refresh_falha provider=ONEDRIVE httpStatus=%d corpo=%s",
                response.code, responseBody.take(500)
            )
            throw IllegalStateException(
                extractErrorMessage(responseBody, "OneDrive refresh falhou: ${response.code}")
            )
        }
        val json = JSONObject(responseBody)

        return OneDriveToken(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token").ifEmpty { refreshToken },
            expiresIn = json.optLong("expires_in", 3600)
        )
    }

    private fun requireClientId(): String =
        BuildConfig.ONEDRIVE_CLIENT_ID.trim().takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(textoTecnico("ONEDRIVE_CLIENT_ID não configurado em secrets.properties"))

    private fun extractErrorMessage(body: String, fallback: String): String {
        if (body.isBlank()) return fallback
        return runCatching {
            val json = JSONObject(body)
            json.optString("error_description")
                .ifBlank { json.optString("error") }
                .ifBlank { fallback }
        }.getOrDefault(fallback)
    }
}
