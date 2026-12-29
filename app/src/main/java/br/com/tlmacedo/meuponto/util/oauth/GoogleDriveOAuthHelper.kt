// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/oauth/GoogleDriveOAuthHelper.kt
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

data class GoogleDriveToken(
    val accessToken: String,
    val refreshToken: String?,
    val expiresIn: Long
)

/**
 * Erro terminal do OAuth do Google: o refresh token foi revogado/expirado
 * (`error=invalid_grant`). Diferente de uma falha transitória de rede/servidor,
 * repetir a chamada não resolve — as credenciais salvas precisam ser descartadas
 * para que a UI volte a pedir uma nova conexão (CHM-20260811-99D8F123).
 */
class GoogleDriveInvalidGrantException(message: String) : IllegalStateException(message)

/**
 * OAuth 2.0 Authorization Code + PKCE para o Google Drive, no mesmo padrão usado por
 * Dropbox/OneDrive (Custom Tabs + deep link, sem SDK do Google, sem dependência de
 * SHA-1/assinatura do pacote). Diferente de Dropbox/OneDrive, o endpoint de token do
 * Google exige client_secret mesmo usando PKCE quando o client OAuth é do tipo
 * "Desktop app" — por isso BuildConfig também expõe GOOGLE_DRIVE_CLIENT_SECRET (não é
 * tratado como segredo real pelo próprio Google para esse tipo de client, é esperado
 * estar embarcado no app instalado).
 */
@Singleton
class GoogleDriveOAuthHelper @Inject constructor(okHttpClient: OkHttpClient) {

    // Ver comentário equivalente em OneDriveOAuthHelper: limita o tempo total da troca
    // de token a 20s em vez dos 120s padrão, pensados para upload/download de backup.
    private val okHttpClient: OkHttpClient =
        okHttpClient.newBuilder().callTimeout(20, TimeUnit.SECONDS).build()

    companion object {
        const val SCOPE = "https://www.googleapis.com/auth/drive.file"
        private const val TOKEN_URL = "https://oauth2.googleapis.com/token"
        private const val AUTH_BASE_URL = "https://accounts.google.com/o/oauth2/v2/auth"
        private const val REDIRECT_PATH = "/oauth2redirect"
    }

    /**
     * Clients OAuth do tipo "Desktop app" do Google não aceitam esquema de redirect
     * arbitrário como Dropbox/OneDrive — só o padrão "client ID revertido"
     * (com.googleusercontent.apps.SEU_CLIENT_ID:/caminho). Usar outro esquema resulta
     * em "Erro 400: invalid_request" na tela de login do Google.
     */
    fun redirectUri(): String = "${reversedClientIdScheme()}:$REDIRECT_PATH"

    private fun reversedClientIdScheme(): String {
        val clientId = requireClientId()
        val prefixo = clientId.substringBefore(".apps.googleusercontent.com")
        return "com.googleusercontent.apps.$prefixo"
    }

    fun buildAuthUrl(codeChallenge: String, state: String): String {
        val clientId = requireClientId()
        return Uri.parse(AUTH_BASE_URL).buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", redirectUri())
            .appendQueryParameter("scope", SCOPE)
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("prompt", "consent")
            .appendQueryParameter("state", state)
            .build()
            .toString()
    }

    fun exchangeCodeForToken(code: String, codeVerifier: String): GoogleDriveToken {
        Timber.tag(LOG_TAG).i(
            "evento=backup_nuvem_oauth_exchange_inicio provider=GOOGLE_DRIVE codeVerifierPresente=%s codeVerifierLen=%d",
            codeVerifier.isNotBlank().toString(), codeVerifier.length
        )
        val body = FormBody.Builder()
            .add("code", code)
            .add("grant_type", "authorization_code")
            .add("client_id", requireClientId())
            .add("client_secret", requireClientSecret())
            .add("redirect_uri", redirectUri())
            .add("code_verifier", codeVerifier)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val responseBody = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            Timber.tag(LOG_TAG).e(
                "evento=backup_nuvem_oauth_exchange_falha provider=GOOGLE_DRIVE httpStatus=%d corpo=%s",
                response.code, responseBody.take(500)
            )
            // Texto do servidor segue cru, na mesma exceção de antes; sem ele, a frase do app com o código HTTP.
            val doServidor = extractErrorMessage(responseBody, fallback = "")
            if (doServidor.isBlank()) throw FalhaDominio(TextoAuth.GOOGLE_DRIVE_OAUTH_FALHOU.texto(response.code))
            throw IllegalStateException(doServidor)
        }
        val json = JSONObject(responseBody)
        Timber.tag(LOG_TAG).i("evento=backup_nuvem_oauth_exchange_sucesso provider=GOOGLE_DRIVE")

        return GoogleDriveToken(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token").ifEmpty { null },
            expiresIn = json.optLong("expires_in", 3600L)
        )
    }

    fun refreshAccessToken(refreshToken: String): GoogleDriveToken {
        val body = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", refreshToken)
            .add("client_id", requireClientId())
            .add("client_secret", requireClientSecret())
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val responseBody = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            Timber.tag(LOG_TAG).e(
                "evento=backup_nuvem_oauth_refresh_falha provider=GOOGLE_DRIVE httpStatus=%d corpo=%s",
                response.code, responseBody.take(500)
            )
            val mensagem =
                extractErrorMessage(responseBody, "Google Drive refresh falhou: ${response.code}")
            val codigoErro =
                runCatching { JSONObject(responseBody).optString("error") }.getOrDefault("")
            if (codigoErro == "invalid_grant") {
                throw GoogleDriveInvalidGrantException(mensagem)
            }
            throw IllegalStateException(mensagem)
        }
        val json = JSONObject(responseBody)

        return GoogleDriveToken(
            accessToken = json.getString("access_token"),
            refreshToken = refreshToken,
            expiresIn = json.optLong("expires_in", 3600L)
        )
    }

    private fun requireClientId(): String =
        BuildConfig.GOOGLE_DRIVE_CLIENT_ID.trim().takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(textoTecnico("GOOGLE_DRIVE_CLIENT_ID não configurado em secrets.properties"))

    private fun requireClientSecret(): String =
        BuildConfig.GOOGLE_DRIVE_CLIENT_SECRET.trim().takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(textoTecnico("GOOGLE_DRIVE_CLIENT_SECRET não configurado em secrets.properties"))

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
