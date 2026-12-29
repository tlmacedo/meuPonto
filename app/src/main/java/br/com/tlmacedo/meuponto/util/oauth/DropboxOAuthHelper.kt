// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/oauth/DropboxOAuthHelper.kt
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

data class DropboxToken(
    val accessToken: String,
    val refreshToken: String?,
    val accountId: String?
)

/**
 * Erro terminal do OAuth do Dropbox: o refresh token foi revogado/expirado
 * (`error=invalid_grant`). Diferente de uma falha transitória de rede/servidor,
 * repetir a chamada não resolve — as credenciais salvas precisam ser descartadas
 * para que a UI volte a pedir uma nova conexão (CHM-20260811-99D8F123).
 */
class DropboxInvalidGrantException(message: String) : IllegalStateException(message)

@Singleton
class DropboxOAuthHelper @Inject constructor(okHttpClient: OkHttpClient) {

    // Ver comentário equivalente em OneDriveOAuthHelper: limita o tempo total da troca
    // de token a 20s em vez dos 120s padrão, pensados para upload/download de backup.
    private val okHttpClient: OkHttpClient =
        okHttpClient.newBuilder().callTimeout(20, TimeUnit.SECONDS).build()

    companion object {
        const val REDIRECT_URI = "meuponto://dropbox-auth"
        private const val TOKEN_URL = "https://api.dropbox.com/oauth2/token"
        private const val AUTH_BASE_URL = "https://www.dropbox.com/oauth2/authorize"
    }

    fun buildAuthUrl(codeChallenge: String, state: String): String {
        val clientId = requireClientId()
        return Uri.parse(AUTH_BASE_URL).buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("token_access_type", "offline")
            .appendQueryParameter("state", state)
            .build()
            .toString()
    }

    fun exchangeCodeForToken(code: String, codeVerifier: String): DropboxToken {
        val clientId = requireClientId()
        Timber.tag(LOG_TAG).i(
            "evento=backup_nuvem_oauth_exchange_inicio provider=DROPBOX codeVerifierPresente=%s codeVerifierLen=%d",
            codeVerifier.isNotBlank().toString(), codeVerifier.length
        )
        val body = FormBody.Builder()
            .add("code", code)
            .add("grant_type", "authorization_code")
            .add("client_id", clientId)
            .add("redirect_uri", REDIRECT_URI)
            .add("code_verifier", codeVerifier)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val responseBody = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            Timber.tag(LOG_TAG).e(
                "evento=backup_nuvem_oauth_exchange_falha provider=DROPBOX httpStatus=%d corpo=%s",
                response.code, responseBody.take(500)
            )
            // Texto do servidor segue cru, na mesma exceção de antes; sem ele, a frase do app com o código HTTP.
            val doServidor = extractErrorMessage(responseBody, fallback = "")
            if (doServidor.isBlank()) throw FalhaDominio(TextoAuth.DROPBOX_OAUTH_FALHOU.texto(response.code))
            throw IllegalStateException(doServidor)
        }
        val json = JSONObject(responseBody)
        Timber.tag(LOG_TAG).i("evento=backup_nuvem_oauth_exchange_sucesso provider=DROPBOX")

        return DropboxToken(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token").ifEmpty { null },
            accountId = json.optString("account_id").ifEmpty { null }
        )
    }

    fun refreshAccessToken(refreshToken: String): DropboxToken {
        val clientId = requireClientId()
        val body = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", refreshToken)
            .add("client_id", clientId)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val responseBody = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            Timber.tag(LOG_TAG).e(
                "evento=backup_nuvem_oauth_refresh_falha provider=DROPBOX httpStatus=%d corpo=%s",
                response.code, responseBody.take(500)
            )
            val mensagem =
                extractErrorMessage(responseBody, "Dropbox refresh falhou: ${response.code}")
            val codigoErro =
                runCatching { JSONObject(responseBody).optString("error") }.getOrDefault("")
            if (codigoErro == "invalid_grant") {
                throw DropboxInvalidGrantException(mensagem)
            }
            throw IllegalStateException(mensagem)
        }
        val json = JSONObject(responseBody)

        return DropboxToken(
            accessToken = json.getString("access_token"),
            refreshToken = refreshToken,
            accountId = null
        )
    }

    private fun requireClientId(): String =
        BuildConfig.DROPBOX_APP_KEY.trim().takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(textoTecnico("DROPBOX_APP_KEY não configurado em secrets.properties"))

    private fun extractErrorMessage(body: String, fallback: String): String {
        if (body.isBlank()) return fallback
        return runCatching {
            val json = JSONObject(body)
            json.optString("error_description")
                .ifBlank { json.optString("error_summary") }
                .ifBlank { json.optString("error") }
                .ifBlank { fallback }
        }.getOrDefault(fallback)
    }
}
