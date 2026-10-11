package br.com.tlmacedo.meuponto.data.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.CatalogoMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File
import java.time.Instant

class ExportadorCatalogoEmbutidoTest {

    private val json = ExportadorCatalogoEmbutido.gerarJson(
        CatalogoMensagensNotificacao.modelos,
        Instant.parse("2026-10-11T12:00:00Z")
    )

    @Test
    fun `o json exportado e 100 por cento valido no parser do app`() {
        val resultado = CatalogoMensagensParser.parse(json)
        assertThat(resultado).isInstanceOf(ResultadoParse.Ok::class.java)
        val catalogo = (resultado as ResultadoParse.Ok).catalogo
        assertThat(catalogo.descartadas).isEmpty()
        assertThat(catalogo.mensagens).hasSize(144)
    }

    @Test
    fun `exportacao preserva ids tom severidade e textos e cobre todos os tipos`() {
        val catalogo = (CatalogoMensagensParser.parse(json) as ResultadoParse.Ok).catalogo
        val porId = catalogo.mensagens.associateBy { it.modelo.id }
        CatalogoMensagensNotificacao.modelos.forEach { original ->
            val volta = porId.getValue(original.id).modelo
            assertThat(volta.tipo).isEqualTo(original.tipo)
            assertThat(volta.tom).isEqualTo(original.tom)
            assertThat(volta.severidade).isEqualTo(original.severidade)
            assertThat(volta.titulo).isEqualTo(original.titulo.trim())
            assertThat(volta.corpo).isEqualTo(original.corpo.trim())
            assertThat(volta.acaoPrincipal).isEqualTo(original.acaoPrincipal)
            assertThat(volta.acaoSecundaria).isEqualTo(original.acaoSecundaria)
        }
        TipoNotificacaoPonto.entries.forEach { tipo ->
            assertThat(catalogo.mensagens.count { it.modelo.tipo == tipo }).isAtLeast(1)
        }
    }

    @Test
    fun `tamanho do arquivo exportado cabe no limite com folga`() {
        assertThat(json.toByteArray(Charsets.UTF_8).size)
            .isLessThan(CatalogoMensagensParser.TAMANHO_MAXIMO_BYTES / 2)
    }

    /**
     * Exportação manual: defina EXPORTAR_MENSAGENS_PARA com o caminho de destino e rode
     * `./gradlew :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests "*ExportadorCatalogoEmbutidoTest.exportar*"`.
     * Sem a variável, o teste não faz nada.
     */
    @Test
    fun exportarParaArquivoQuandoSolicitado() {
        val destino = System.getenv("EXPORTAR_MENSAGENS_PARA") ?: return
        File(destino).apply { parentFile?.mkdirs() }.writeText(json + "\n")
    }
}
