package br.com.tlmacedo.meuponto.data.notificacao

import com.google.common.truth.Truth.assertThat
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test

class OkHttpCatalogoFetcherTest {

    private fun cliente(
        codigo: Int,
        corpo: String = "",
        etag: String? = null,
        capturar: (Request) -> Unit = {}
    ) = OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
        capturar(chain.request())
        Response.Builder()
            .request(chain.request()).protocol(Protocol.HTTP_1_1).code(codigo).message("m")
            .apply { if (etag != null) header("ETag", etag) }
            .body(corpo.toResponseBody("application/json".toMediaType()))
            .build()
    }).build()

    @Test
    fun `200 devolve corpo e etag`() {
        val r = OkHttpCatalogoFetcher(cliente(200, "{}", "\"abc\"")).buscar("https://x.test/m.json", null)
        assertThat(r).isEqualTo(RespostaCatalogo.Corpo("{}", "\"abc\""))
    }

    @Test
    fun `envia if none match quando ha etag`() {
        var enviado: String? = null
        OkHttpCatalogoFetcher(cliente(304) { enviado = it.header("If-None-Match") })
            .buscar("https://x.test/m.json", "\"abc\"")
        assertThat(enviado).isEqualTo("\"abc\"")
    }

    @Test
    fun `304 e nao modificado e erro http e falha`() {
        assertThat(OkHttpCatalogoFetcher(cliente(304)).buscar("https://x.test/m.json", "\"a\""))
            .isEqualTo(RespostaCatalogo.NaoModificado)
        assertThat(OkHttpCatalogoFetcher(cliente(500)).buscar("https://x.test/m.json", null))
            .isInstanceOf(RespostaCatalogo.Falha::class.java)
    }

    @Test
    fun `corpo acima do limite e falha`() {
        val gigante = "x".repeat(CatalogoMensagensParser.TAMANHO_MAXIMO_BYTES + 1)
        assertThat(OkHttpCatalogoFetcher(cliente(200, gigante)).buscar("https://x.test/m.json", null))
            .isInstanceOf(RespostaCatalogo.Falha::class.java)
    }

    @Test
    fun `excecao de rede vira falha`() {
        val cliente = OkHttpClient.Builder().addInterceptor(Interceptor { throw java.io.IOException("offline") }).build()
        assertThat(OkHttpCatalogoFetcher(cliente).buscar("https://x.test/m.json", null))
            .isInstanceOf(RespostaCatalogo.Falha::class.java)
    }

    @Test
    fun `resposta recebida por http apos redirect e falha`() {
        val cliente = OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
            Response.Builder()
                .request(chain.request().newBuilder().url("http://x.test/m.json").build())
                .protocol(Protocol.HTTP_1_1).code(200).message("m")
                .body("{}".toResponseBody("application/json".toMediaType()))
                .build()
        }).build()
        assertThat(OkHttpCatalogoFetcher(cliente).buscar("https://x.test/m.json", null))
            .isEqualTo(RespostaCatalogo.Falha("redirecionado para HTTP"))
    }
}
