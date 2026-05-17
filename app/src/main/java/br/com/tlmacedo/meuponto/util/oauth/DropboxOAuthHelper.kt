// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/oauth/DropboxOAuthHelper.kt
package br.com.tlmacedo.meuponto.util.oauth

import br.com.tlmacedo.meuponto.BuildConfig
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class DropboxToken(
    val accessToken: String,
    val refreshToken: String?,
    val accountId: String?
)

@Singleton
class DropboxOAuthHelper @Inject constructor(private val okHttpClient: OkHttpClient) {

    companion object {
        const val REDIRECT_URI = "meuponto://dropbox-auth"
        private const val TOKEN_URL = "https://api.dropbox.com/oauth2/token"
        private const val AUTH_BASE_URL = "https://www.dropbox.com/oauth2/authorize"
    }

    fun buildAuthUrl(codeChallenge: String, state: String): String {
        val clientId = BuildConfig.DROPBOX_APP_KEY
        return "$AUTH_BASE_URL" +
            "?response_type=code" +
            "&client_id=$clientId" +
            "&redirect_uri=${android.net.Uri.encode(REDIRECT_URI)}" +
            "&code_challenge=$codeChallenge" +
            "&code_challenge_method=S256" +
            "&token_access_type=offline" +
            "&state=$state"
    }

    fun exchangeCodeForToken(code: String, codeVerifier: String): DropboxToken {
        val body = FormBody.Builder()
            .add("code", code)
            .add("grant_type", "authorization_code")
            .add("client_id", BuildConfig.DROPBOX_APP_KEY)
            .add("redirect_uri", REDIRECT_URI)
            .add("code_verifier", codeVerifier)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val json = JSONObject(response.body!!.string())

        return DropboxToken(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token").ifEmpty { null },
            accountId = json.optString("account_id").ifEmpty { null }
        )
    }

    fun refreshAccessToken(refreshToken: String): DropboxToken {
        val body = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", refreshToken)
            .add("client_id", BuildConfig.DROPBOX_APP_KEY)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val json = JSONObject(response.body!!.string())

        return DropboxToken(
            accessToken = json.getString("access_token"),
            refreshToken = refreshToken,
            accountId = null
        )
    }
}
