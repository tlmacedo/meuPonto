package br.com.tlmacedo.meuponto.domain.service

import br.com.tlmacedo.meuponto.domain.usecase.assinatura.RestaurarComprasUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Orquestra a sincronização local da assinatura com a Google Play.
 *
 * Responsabilidades:
 * - restaurar compras no start do app;
 * - restaurar compras quando o app volta do background;
 * - evitar chamadas duplicadas em sequência curta.
 */
@Singleton
class AssinaturaSyncManager @Inject constructor(
    private val restaurarComprasUseCase: RestaurarComprasUseCase
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    @Volatile
    private var ultimaSincronizacaoEmMillis: Long = 0L

    private val intervaloMinimoEntreSincronizacoesMillis = 60_000L

    fun sincronizarAgora(
        motivo: String,
        forcar: Boolean = false
    ) {
        scope.launch {
            val agora = System.currentTimeMillis()
            val intervalo = agora - ultimaSincronizacaoEmMillis

            if (!forcar && intervalo < intervaloMinimoEntreSincronizacoesMillis) {
                Timber.d(
                    "Sincronização de assinatura ignorada por debounce. motivo=%s intervalo=%dms",
                    motivo,
                    intervalo
                )
                return@launch
            }

            if (!mutex.tryLock()) {
                Timber.d("Sincronização de assinatura já em andamento. motivo=%s", motivo)
                return@launch
            }

            try {
                ultimaSincronizacaoEmMillis = agora
                Timber.d("Sincronizando assinatura. motivo=%s", motivo)
                restaurarComprasUseCase()
            } catch (erro: Exception) {
                Timber.w(erro, "Falha ao sincronizar assinatura. motivo=%s", motivo)
            } finally {
                mutex.unlock()
            }
        }
    }
}
