package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class AberturaSeguraTest {

    private class Recurso(val fechamentos: AtomicInteger) : AutoCloseable {
        override fun close() {
            fechamentos.incrementAndGet()
        }
    }

    @Test
    fun `cancelar enquanto a abertura roda fecha o recurso quando ela termina`() = runBlocking {
        val fechamentos = AtomicInteger(0)
        val iniciou = CountDownLatch(1)
        val liberar = CountDownLatch(1)

        val job = launch(Dispatchers.Default) {
            manterAberto(
                abrir = {
                    iniciou.countDown()
                    liberar.await() // abertura lenta, ainda em andamento quando o cancelamento chega
                    Recurso(fechamentos)
                },
                aoAbrir = {}
            )
        }
        assertThat(iniciou.await(5, TimeUnit.SECONDS)).isTrue()
        job.cancel()
        liberar.countDown()
        job.join()

        assertThat(fechamentos.get()).isEqualTo(1)
    }

    @Test
    fun `cancelar depois de aberto fecha uma vez e entrega o recurso ao chamador`() = runBlocking {
        val fechamentos = AtomicInteger(0)
        val entregue = CountDownLatch(1)
        var recebido: Recurso? = null

        val job = launch(Dispatchers.Default) {
            manterAberto(abrir = { Recurso(fechamentos) }, aoAbrir = { recebido = it; entregue.countDown() })
        }
        assertThat(entregue.await(5, TimeUnit.SECONDS)).isTrue()
        job.cancel()
        job.join()

        assertThat(recebido).isNotNull()
        assertThat(fechamentos.get()).isEqualTo(1)
    }

    @Test
    fun `abertura que falha entrega null e nao fecha nada`() = runBlocking {
        val entregue = CountDownLatch(1)
        var recebido: Recurso? = Recurso(AtomicInteger())

        val job = launch(Dispatchers.Default) {
            manterAberto<Recurso>(abrir = { null }, aoAbrir = { recebido = it; entregue.countDown() })
        }
        assertThat(entregue.await(5, TimeUnit.SECONDS)).isTrue()
        job.cancel()
        job.join()

        assertThat(recebido).isNull()
    }
}
