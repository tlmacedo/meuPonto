// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/remote/api/ChamadoAuthInterceptor.kt
package br.com.tlmacedo.meuponto.data.remote.api

import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import com.google.gson.Gson
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Injeta o JWT do device em todas as chamadas ao backend de chamados.
 * Registrar e refresh são públicas — sem token não há problema, o header só
 * é adicionado quando existe.
 */
@Singleton
class ChamadoAuthInterceptor @Inject constructor(
    private val syncPreferences: ChamadoSyncPreferences,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = syncPreferences.accessToken

        val request = original.newBuilder()
            .header("X-App-Version", BuildConfig.VERSION_NAME)
            .header("X-Device-Id", syncPreferences.installationId)
            .apply {
                if (!token.isNullOrBlank() && original.header("Authorization") == null) {
                    header("Authorization", "Bearer $token")
                }
            }
            .build()

        return chain.proceed(request)
    }
}

/**
 * Em 401, tenta renovar o access token com o refresh token (rotacionado pelo
 * backend). Se o refresh falhar, limpa os tokens: o próximo ciclo de sync
 * re-registra o dispositivo (operação idempotente por codigo_dispositivo).
 */
@Singleton
class ChamadoTokenAuthenticator @Inject constructor(
    private val syncPreferences: ChamadoSyncPreferences,
    private val gson: Gson,
) : Authenticator {

    private val refreshClient by lazy { OkHttpClient() }

    override fun authenticate(route: Route?, response: Response): Request? {
        // Evita loop: apenas uma tentativa de refresh por requisição.
        if (response.priorResponse != null) {
            return null
        }

        // Falha no próprio refresh: não insistir.
        if (response.request.url.encodedPath.endsWith("/mobile/auth/refresh")) {
            return null
        }

        val dispositivoId = syncPreferences.dispositivoId
        val refreshToken = syncPreferences.refreshToken

        if (dispositivoId.isNullOrBlank() || refreshToken.isNullOrBlank()) {
            return null
        }

        val novoAccessToken = synchronized(this) {
            // Outra thread pode já ter renovado enquanto esta aguardava o lock.
            val atual = syncPreferences.accessToken
            val tokenDaRequisicao =
                response.request.header("Authorization")?.removePrefix("Bearer ")
            if (!atual.isNullOrBlank() && atual != tokenDaRequisicao) {
                atual
            } else {
                renovarTokens(response, dispositivoId, refreshToken)
            }
        } ?: return null

        return response.request.newBuilder()
            .header("Authorization", "Bearer $novoAccessToken")
            .build()
    }

    private fun renovarTokens(
        response: Response,
        dispositivoId: String,
        refreshToken: String
    ): String? {
        return try {
            val refreshUrl = response.request.url.newBuilder()
                .encodedPath("/api/v1/mobile/auth/refresh")
                .query(null)
                .build()

            val body =
                gson.toJson(mapOf("dispositivoId" to dispositivoId, "refreshToken" to refreshToken))
                    .toRequestBody("application/json".toMediaType())

            val refreshResponse = refreshClient.newCall(
                Request.Builder().url(refreshUrl).post(body).build()
            ).execute()

            refreshResponse.use { resp ->
                if (!resp.isSuccessful) {
                    Timber.w("Refresh do token de chamados falhou: HTTP ${resp.code}. Tokens limpos.")
                    syncPreferences.limparTokens()
                    return null
                }

                val tokens = gson.fromJson(
                    resp.body?.string(),
                    br.com.tlmacedo.meuponto.data.remote.dto.chamado.DispositivoTokensDto::class.java
                ) ?: return null

                syncPreferences.accessToken = tokens.accessToken
                syncPreferences.refreshToken = tokens.refreshToken
                tokens.accessToken
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao renovar token do backend de chamados")
            null
        }
    }
}
