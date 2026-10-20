// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/CachePaginasPdf.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.io.File

/** Fonte de páginas renderizáveis (o PdfRenderer real, ou uma falsa nos testes). */
interface FontePaginasPdf<T> : AutoCloseable {
    val quantidade: Int

    /** Renderiza a página [indice] com a largura pedida. Chamada serial e fora da thread principal. */
    fun renderizar(indice: Int, larguraPx: Int): T
}

/**
 * Cache pequeno (LRU) de páginas renderizadas. O `PdfRenderer` só aceita uma página aberta por
 * vez, então as renderizações são serializadas por um [Mutex]; só as páginas visíveis são pedidas.
 * Depois de [fechar] nada mais é renderizado e a fonte é fechada uma única vez.
 */
class CachePaginasPdf<T : Any>(
    private val fonte: FontePaginasPdf<T>,
    private val capacidade: Int = 4
) {
    private val mutex = Mutex()
    private val cache = object : LinkedHashMap<Pair<Int, Int>, T>(capacidade + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<Int, Int>, T>?): Boolean =
            size > capacidade
    }
    private var fechado = false

    val quantidade: Int get() = fonte.quantidade

    /** Página [indice] na largura [larguraPx], ou null se fora do intervalo, fechado ou com falha. */
    suspend fun pagina(indice: Int, larguraPx: Int): T? = mutex.withLock {
        if (fechado || indice !in 0 until fonte.quantidade) return@withLock null
        val chave = indice to larguraPx
        cache[chave]?.let { return@withLock it }
        try {
            fonte.renderizar(indice, larguraPx).also { cache[chave] = it }
        } catch (e: Exception) {
            Timber.w(e, "Falha ao renderizar página do PDF")
            null
        }
    }

    suspend fun fechar() = mutex.withLock {
        if (fechado) return@withLock
        fechado = true
        cache.clear()
        try {
            fonte.close()
        } catch (e: Exception) {
            Timber.w(e, "Falha ao fechar o PdfRenderer")
        }
    }
}

/** Fonte real: abre o arquivo com [PdfRenderer] e devolve bitmaps com fundo branco. */
class PdfRendererFonte private constructor(
    private val descritor: ParcelFileDescriptor,
    private val renderer: PdfRenderer
) : FontePaginasPdf<Bitmap> {

    override val quantidade: Int = renderer.pageCount

    override fun renderizar(indice: Int, larguraPx: Int): Bitmap {
        renderer.openPage(indice).use { pagina ->
            val largura = larguraPx.coerceAtLeast(1)
            val altura = (largura.toLong() * pagina.height / pagina.width.coerceAtLeast(1))
                .toInt().coerceIn(1, MAX_ALTURA_PX)
            val bitmap = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888)
            // O renderer não pinta o fundo; sem isso a página sairia transparente.
            bitmap.eraseColor(android.graphics.Color.WHITE)
            pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bitmap
        }
    }

    override fun close() {
        try {
            renderer.close()
        } finally {
            descritor.close()
        }
    }

    companion object {
        private const val MAX_ALTURA_PX = 6000

        /** Abre o PDF ou devolve null se não abrir (corrompido, protegido, arquivo sumiu). */
        fun abrir(arquivo: File): PdfRendererFonte? = try {
            val fd = ParcelFileDescriptor.open(arquivo, ParcelFileDescriptor.MODE_READ_ONLY)
            try {
                PdfRendererFonte(fd, PdfRenderer(fd))
            } catch (e: Exception) {
                fd.close()
                throw e
            }
        } catch (e: Exception) {
            Timber.w(e, "Não foi possível abrir o PDF")
            null
        }
    }
}
