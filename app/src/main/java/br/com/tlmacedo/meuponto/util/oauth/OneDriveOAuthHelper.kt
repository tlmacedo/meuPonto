// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/oauth/OneDriveOAuthHelper.kt
package br.com.tlmacedo.meuponto.util.oauth

import br.com.tlmacedo.meuponto.BuildConfig
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class OneDriveToken(
    val accessToken: String,
    val refreshToken: String?,
    val expiresIn: Long
)

@Singleton
class OneDriveOAuthHelper @Inject constructor(private val okHttpClient: OkHttpClient) {

    companion object {
        const val REDIRECT_URI = "meuponto://onedrive-auth"
        private const val AUTH_BASE_URL =
            "https://login.microsoftonline.com/common/oauth2/v2.0/authorize"
        private const val TOKEN_URL =
            "https://login.microsoftonline.com/common/oauth2/v2.0/token"
        private const val SCOPES =
            "Files.ReadWrite offline_access User.Read"
    }

    fun buildAuthUrl(codeChallenge: String, state: String): String {
        val clientId = BuildConfig.ONEDRIVE_CLIENT_ID
        val scopeEncoded = android.net.Uri.encode(SCOPES)
        val redirectEncoded = android.net.Uri.encode(REDIRECT_URI)
        return "$AUTH_BASE_URL" +
            "?response_type=code" +
            "&client_id=$clientId" +
            "&redirect_uri=$redirectEncoded" +
            "&scope=$scopeEncoded" +
            "&code_challenge=$codeChallenge" +
            "&code_challenge_method=S256" +
            "&state=$state"
    }

    fun exchangeCodeForToken(code: String, codeVerifier: String): OneDriveToken {
        val body = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("client_id", BuildConfig.ONEDRIVE_CLIENT_ID)
            .add("code", code)
            .add("redirect_uri", REDIRECT_URI)
            .add("code_verifier", codeVerifier)
            .add("scope", SCOPES)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val json = JSONObject(response.body!!.string())

        return OneDriveToken(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token").ifEmpty { null },
            expiresIn = json.optLong("expires_in", 3600)
        )
    }

    fun refreshAccessToken(refreshToken: String): OneDriveToken {
        val body = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("client_id", BuildConfig.ONEDRIVE_CLIENT_ID)
            .add("refresh_token", refreshToken)
            .add("scope", SCOPES)
            .build()

        val request = Request.Builder().url(TOKEN_URL).post(body).build()
        val response = okHttpClient.newCall(request).execute()
        val json = JSONObject(response.body!!.string())

        return OneDriveToken(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token").ifEmpty { refreshToken },
            expiresIn = json.optLong("expires_in", 3600)
        )
    }
}
