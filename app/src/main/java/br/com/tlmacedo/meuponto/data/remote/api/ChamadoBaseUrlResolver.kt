// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/remote/api/ChamadoBaseUrlResolver.kt
package br.com.tlmacedo.meuponto.data.remote.api

import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolve em runtime qual base URL do backend de chamados usar.
 *
 * `CHAMADO_API_BASE_URL` pode conter uma lista separada por vírgula (build debug:
 * IP do computador na rede local, endereço do emulador, localhost). Neste caso, o
 * resolver sonda `GET /health` em cada candidato, na ordem, e fixa o primeiro que
 * responder — persistindo a escolha para as próximas aberturas do app. Com um
 * único candidato (release → VPS), retorna direto, sem sondagem.
 *
 * Quando uma requisição falha com erro de conexão, [invalidar] força nova
 * sondagem na próxima tentativa (cobre troca de IP do computador na rede).
 */
@Singleton
class ChamadoBaseUrlResolver @Inject constructor(
    private val syncPreferences: ChamadoSyncPreferences,
) {
    private val candidatos: List<HttpUrl> = BuildConfig.CHAMADO_API_BASE_URL
        .split(',')
        .map { it.trim().trimEnd('/') }
        .filter { it.isNotBlank() }
        .mapNotNull { "$it/".toHttpUrlOrNull() }

    @Volatile
    private var baseUrlResolvida: HttpUrl? = null

    // Client mínimo e sem interceptors próprios, só para a sondagem de /health.
    private val probeClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .build()

    val possuiCandidatos: Boolean get() = candidatos.isNotEmpty()

    /** Base para construção do Retrofit (placeholder; o interceptor reescreve). */
    val baseUrlInicial: HttpUrl? get() = candidatos.firstOrNull()

    /**
     * Base URL a usar agora. Bloqueante (sonda a rede) — deve ser chamada fora da
     * main thread; o interceptor de rede do OkHttp já garante isso.
     */
    fun baseUrlAtual(): HttpUrl? {
        baseUrlResolvida?.let { return it }
        if (candidatos.isEmpty()) return null
        if (candidatos.size == 1) {
            val candidata = candidatos.first()
            baseUrlResolvida = candidata
            // Uma URL saudável de outra compilação (por exemplo, um IP local
            // de debug) não pode continuar aparecendo no diagnóstico atual.
            if (syncPreferences.ultimaBaseUrlOk != candidata.toString()) {
                syncPreferences.ultimaBaseUrlOk = candidata.toString()
            }
            return baseUrlResolvida
        }

        synchronized(this) {
            baseUrlResolvida?.let { return it }

            // Prioriza o último candidato que funcionou (persistido).
            val ultimaOk = syncPreferences.ultimaBaseUrlOk?.toHttpUrlOrNull()
            val ordem = if (ultimaOk != null && candidatos.contains(ultimaOk)) {
                listOf(ultimaOk) + candidatos.filter { it != ultimaOk }
            } else {
                candidatos
            }

            for (candidato in ordem) {
                if (respondeHealth(candidato)) {
                    Timber.i("ChamadoBaseUrlResolver: backend encontrado em %s", candidato)
                    baseUrlResolvida = candidato
                    syncPreferences.ultimaBaseUrlOk = candidato.toString()
                    syncPreferences.registrarTentativa("ONLINE")
                    return candidato
                }
            }

            Timber.w(
                "ChamadoBaseUrlResolver: nenhum candidato respondeu (%s)",
                candidatos.joinToString()
            )
            syncPreferences.registrarTentativa("OFFLINE", "Nenhum endpoint respondeu ao /health")
            // Sem backend alcançável: devolve o primeiro para a requisição falhar
            // com erro de conexão normal (o outbox/WorkManager tratam o retry).
            return ordem.first()
        }
    }

    /** Descarta a base resolvida — a próxima requisição sonda os candidatos de novo. */
    fun invalidar() {
        if (candidatos.size > 1 && baseUrlResolvida != null) {
            Timber.i(
                "ChamadoBaseUrlResolver: base %s invalidada, nova sondagem no próximo uso",
                baseUrlResolvida
            )
            baseUrlResolvida = null
        }
    }

    fun urlConfigurada(): String? {
        val ultimaOk = syncPreferences.ultimaBaseUrlOk?.toHttpUrlOrNull()
        return ultimaOk
            ?.takeIf { candidatos.contains(it) }
            ?.toString()
            ?: candidatos.firstOrNull()?.toString()
    }

    private fun respondeHealth(base: HttpUrl): Boolean = runCatching {
        val request = Request.Builder()
            .url(base.newBuilder().addPathSegment("health").build())
            .get()
            .build()
        probeClient.newCall(request).execute().use { it.isSuccessful }
    }.getOrDefault(false)
}
