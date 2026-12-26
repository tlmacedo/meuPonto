package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CachePaginasPdfTest {

    private class FonteFalsa(override val quantidade: Int) : FontePaginasPdf<String> {
        val renderizadas = mutableListOf<Int>()
        var fechada = 0
        override fun renderizar(indice: Int, larguraPx: Int): String {
            renderizadas += indice
            return "p$indice@$larguraPx"
        }

        override fun close() {
            fechada++
        }
    }

    @Test
    fun `pagina renderiza sob demanda e reaproveita do cache`() = runTest {
        val fonte = FonteFalsa(10)
        val cache = CachePaginasPdf(fonte, capacidade = 3)

        assertThat(cache.pagina(0, 800)).isEqualTo("p0@800")
        assertThat(cache.pagina(0, 800)).isEqualTo("p0@800")

        assertThat(fonte.renderizadas).containsExactly(0)
    }

    @Test
    fun `cache descarta a pagina menos usada ao passar da capacidade`() = runTest {
        val fonte = FonteFalsa(10)
        val cache = CachePaginasPdf(fonte, capacidade = 2)

        cache.pagina(0, 800)
        cache.pagina(1, 800)
        cache.pagina(0, 800) // 0 vira a mais recente
        cache.pagina(2, 800) // expulsa a 1
        cache.pagina(1, 800) // precisa renderizar de novo

        assertThat(fonte.renderizadas).containsExactly(0, 1, 2, 1).inOrder()
    }

    @Test
    fun `largura diferente renderiza de novo`() = runTest {
        val fonte = FonteFalsa(3)
        val cache = CachePaginasPdf(fonte, capacidade = 3)
        cache.pagina(0, 400)
        cache.pagina(0, 800)
        assertThat(fonte.renderizadas).hasSize(2)
    }

    @Test
    fun `indice fora do intervalo devolve nulo sem renderizar`() = runTest {
        val fonte = FonteFalsa(2)
        val cache = CachePaginasPdf(fonte, capacidade = 2)
        assertThat(cache.pagina(5, 800)).isNull()
        assertThat(cache.pagina(-1, 800)).isNull()
        assertThat(fonte.renderizadas).isEmpty()
    }

    @Test
    fun `fechar fecha a fonte uma so vez e depois nao renderiza mais`() = runTest {
        val fonte = FonteFalsa(2)
        val cache = CachePaginasPdf(fonte, capacidade = 2)
        cache.pagina(0, 800)

        cache.fechar()
        cache.fechar()

        assertThat(fonte.fechada).isEqualTo(1)
        assertThat(cache.pagina(1, 800)).isNull()
        assertThat(fonte.renderizadas).containsExactly(0)
    }

    @Test
    fun `falha ao renderizar devolve nulo e nao derruba o cache`() = runTest {
        val fonte = object : FontePaginasPdf<String> {
            override val quantidade = 2
            override fun renderizar(indice: Int, larguraPx: Int): String {
                if (indice == 0) error("PDF corrompido")
                return "ok"
            }

            override fun close() = Unit
        }
        val cache = CachePaginasPdf(fonte, capacidade = 2)
        assertThat(cache.pagina(0, 800)).isNull()
        assertThat(cache.pagina(1, 800)).isEqualTo("ok")
    }

    @Test
    fun `sem memoria ao renderizar devolve erro de pagina com mensagem e esvazia o cache`() = runTest {
        var estourar = true
        val fonte = object : FontePaginasPdf<String> {
            override val quantidade = 3
            override fun renderizar(indice: Int, larguraPx: Int): String {
                if (indice == 1 && estourar) throw OutOfMemoryError("bitmap grande")
                return "p$indice"
            }

            override fun close() = Unit
        }
        val cache = CachePaginasPdf(fonte, capacidade = 3)
        cache.pagina(0, 800)

        val r = cache.carregar(1, 800)

        assertThat(r).isInstanceOf(ResultadoPagina.Erro::class.java)
        assertThat(recursosDeArquivo().getString((r as ResultadoPagina.Erro).mensagem)).contains("memória")
        estourar = false
        assertThat(cache.carregar(1, 800)).isEqualTo(ResultadoPagina.Ok("p1"))
    }

    @Test
    fun `carregar devolve Ok na pagina normal e Erro fora do intervalo`() = runTest {
        val cache = CachePaginasPdf(FonteFalsa(2), capacidade = 2)
        assertThat(cache.carregar(0, 800)).isEqualTo(ResultadoPagina.Ok("p0@800"))
        assertThat(cache.carregar(9, 800)).isInstanceOf(ResultadoPagina.Erro::class.java)
    }

    @Test
    fun `dimensoes limitam o total de pixels mantendo a proporcao`() {
        // Página muito alta (1:10): 1600 de largura daria 16000 de altura.
        val (l, a) = dimensoesDaPagina(larguraDesejadaPx = 1600, larguraPagina = 100, alturaPagina = 1000)
        assertThat(l.toLong() * a).isAtMost(MAX_PIXELS_PAGINA)
        assertThat(a.toDouble() / l).isWithin(0.05).of(10.0)
    }

    @Test
    fun `dimensoes de pagina A4 na largura pedida ficam dentro do limite sem reduzir`() {
        val (l, a) = dimensoesDaPagina(larguraDesejadaPx = 1080, larguraPagina = 595, alturaPagina = 842)
        assertThat(l).isEqualTo(1080)
        assertThat(a).isEqualTo(1528)
    }

    @Test
    fun `dimensoes nunca passam de 1600 de largura nem ficam abaixo de 1`() {
        assertThat(dimensoesDaPagina(5000, 595, 842).first).isAtMost(1600)
        val (l, a) = dimensoesDaPagina(0, 0, 0)
        assertThat(l).isAtLeast(1)
        assertThat(a).isAtLeast(1)
    }
}
