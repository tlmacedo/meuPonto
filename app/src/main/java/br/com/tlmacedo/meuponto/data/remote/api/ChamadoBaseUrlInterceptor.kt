// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/remote/api/ChamadoBaseUrlInterceptor.kt
package br.com.tlmacedo.meuponto.data.remote.api

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reescreve scheme/host/porta de cada requisição do client de chamados para a
 * base URL resolvida em runtime (ver [ChamadoBaseUrlResolver]). Em erro de
 * conexão, invalida a base resolvida para que a próxima tentativa sonde os
 * candidatos de novo (ex.: IP do computador mudou na rede local).
 */
@Singleton
class ChamadoBaseUrlInterceptor @Inject constructor(
    private val resolver: ChamadoBaseUrlResolver,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val base = resolver.baseUrlAtual() ?: return chain.proceed(original)

        val novaUrl = original.url.newBuilder()
            .scheme(base.scheme)
            .host(base.host)
            .port(base.port)
            .build()

        val request = original.newBuilder().url(novaUrl).build()

        return try {
            chain.proceed(request)
        } catch (e: IOException) {
            if (e is ConnectException || e is SocketTimeoutException) {
                resolver.invalidar()
            }
            throw e
        }
    }
}
