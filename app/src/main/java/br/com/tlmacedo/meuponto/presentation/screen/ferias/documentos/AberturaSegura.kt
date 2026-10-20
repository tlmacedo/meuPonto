// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/AberturaSegura.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext

/**
 * Abre um recurso (ex.: o PdfRenderer) fora da thread principal, entrega-o por [aoAbrir] e o mantém
 * aberto até a coroutine ser cancelada; então fecha. Se o cancelamento chegar enquanto [abrir] ainda
 * roda, a abertura termina e o recurso é fechado do mesmo jeito (nunca vaza).
 */
internal suspend fun <F : AutoCloseable> manterAberto(
    abrir: () -> F?,
    aoAbrir: (F?) -> Unit
): Nothing {
    var aberto: F? = null
    try {
        // A atribuição fica DENTRO do bloco não cancelável: se o cancelamento chegar enquanto abre,
        // o withContext pode lançar ao voltar e o resultado seria perdido sem esta atribuição.
        withContext(Dispatchers.IO + NonCancellable) { aberto = abrir() }
        aoAbrir(aberto)
        awaitCancellation()
    } finally {
        withContext(NonCancellable + Dispatchers.IO) { aberto?.close() }
    }
}
