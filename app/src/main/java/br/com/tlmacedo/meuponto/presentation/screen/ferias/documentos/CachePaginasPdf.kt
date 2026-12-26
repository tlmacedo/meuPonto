// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/CachePaginasPdf.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import timber.log.Timber
import java.io.File

/** Fonte de páginas renderizáveis (o PdfRenderer real, ou uma falsa nos testes). */
interface FontePaginasPdf<T> : AutoCloseable {
    val quantidade: Int

    /** Renderiza a página [indice] com a largura pedida. Chamada serial e fora da thread principal. */
    fun renderizar(indice: Int, larguraPx: Int): T
}

/** Resultado de renderizar uma página: o valor ou a mensagem (recurso) para mostrar ao usuário. */
sealed interface ResultadoPagina<out T> {
    data class Ok<T>(val valor: T) : ResultadoPagina<T>
    data class Erro(@StringRes val mensagem: Int) : ResultadoPagina<Nothing>
}

@StringRes
val MENSAGEM_SEM_MEMORIA: Int = R.string.ferias_docs_sem_memoria

/** Teto de pixels por página renderizada (1600 x 2400 = ~15 MB em ARGB_8888). */
const val MAX_PIXELS_PAGINA: Long = 1600L * 2400L
private const val LARGURA_MAXIMA_PAGINA_PX = 1600

/**
 * Dimensões (largura, altura) em pixels para renderizar uma página: respeita a proporção, limita a
 * largura e o total de pixels em [MAX_PIXELS_PAGINA] (páginas muito altas encolhem em vez de estourar a memória).
 */
fun dimensoesDaPagina(larguraDesejadaPx: Int, larguraPagina: Int, alturaPagina: Int): Pair<Int, Int> {
    var largura = larguraDesejadaPx.coerceIn(1, LARGURA_MAXIMA_PAGINA_PX)
    var altura = if (larguraPagina > 0 && alturaPagina > 0) {
        (largura.toLong() * alturaPagina / larguraPagina).coerceAtLeast(1)
    } else {
        // Sem medidas confiáveis: assume proporção A4.
        (largura.toLong() * 297 / 210).coerceAtLeast(1)
    }
    if (largura.toLong() * altura > MAX_PIXELS_PAGINA) {
        val fator = kotlin.math.sqrt(MAX_PIXELS_PAGINA.toDouble() / (largura.toDouble() * altura))
        largura = (largura * fator).toInt().coerceAtLeast(1)
        altura = (altura * fator).toLong().coerceAtLeast(1)
        while (largura.toLong() * altura > MAX_PIXELS_PAGINA) altura--
    }
    return largura to altura.toInt()
}

/**
 * Cache pequeno (LRU) de páginas renderizadas. O `PdfRenderer` só aceita uma página aberta por
 * vez, então as renderizações são serializadas por um [Mutex]; só as páginas visíveis são pedidas.
 * Depois de [fechar] nada mais é renderizado e a fonte é fechada uma única vez.
 */
class CachePaginasPdf<T : Any>(
    private val fonte: FontePaginasPdf<T>,
    private val capacidade: Int = 4
) : AutoCloseable {
    private val mutex = Mutex()
    private val cache = object : LinkedHashMap<Pair<Int, Int>, T>(capacidade + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<Int, Int>, T>?): Boolean =
            size > capacidade
    }
    private var fechado = false

    val quantidade: Int get() = fonte.quantidade

    /** Página [indice] na largura [larguraPx], ou null se fora do intervalo, fechado ou com falha. */
    suspend fun pagina(indice: Int, larguraPx: Int): T? =
        (carregar(indice, larguraPx) as? ResultadoPagina.Ok)?.valor

    /**
     * Como [pagina], mas diz por que falhou: a tela mostra a mensagem em vez de um indicador eterno.
     * Falta de memória (comum em PDF grande) esvazia o cache para a próxima página ter chance.
     */
    suspend fun carregar(indice: Int, larguraPx: Int): ResultadoPagina<T> = mutex.withLock {
        if (fechado || indice !in 0 until fonte.quantidade) {
            return@withLock ResultadoPagina.Erro(R.string.ferias_docs_pagina_indisponivel)
        }
        val chave = indice to larguraPx
        cache[chave]?.let { return@withLock ResultadoPagina.Ok(it) }
        try {
            ResultadoPagina.Ok(fonte.renderizar(indice, larguraPx).also { cache[chave] = it })
        } catch (e: OutOfMemoryError) {
            Timber.w(e, "Sem memória para renderizar página do PDF")
            cache.clear()
            ResultadoPagina.Erro(MENSAGEM_SEM_MEMORIA)
        } catch (e: Exception) {
            Timber.w(e, "Falha ao renderizar página do PDF")
            ResultadoPagina.Erro(R.string.ferias_docs_erro_pagina)
        }
    }

    /** Para uso em [manterAberto] (já numa thread de IO). Idempotente, como [fechar]. */
    override fun close() = runBlocking { fechar() }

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
            val (largura, altura) = dimensoesDaPagina(larguraPx, pagina.width, pagina.height)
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
