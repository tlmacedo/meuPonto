package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime

class TextosDocumentosFeriasTest {

    private val res = recursosDeArquivo()


    private fun doc(
        tipo: TipoDocumentoFerias = TipoDocumentoFerias.AVISO_FERIAS,
        nome: String? = null,
        mime: String = "application/pdf"
    ) = DocumentoFerias(
        id = 1,
        ausenciaId = 10,
        tipo = tipo,
        nome = nome,
        arquivoPath = "ausencias/documentos_ferias/a.pdf",
        mimeType = mime,
        tamanhoBytes = 1000,
        hash = null,
        criadoEm = LocalDateTime.of(2026, 10, 18, 9, 30)
    )

    @Test
    fun `titulo do documento sem nome e o rotulo do tipo`() {
        assertThat(TextosDocumentosFerias.tituloDocumento(res, doc())).isEqualTo("Aviso de férias")
    }

    @Test
    fun `titulo do documento com nome e o nome livre`() {
        assertThat(TextosDocumentosFerias.tituloDocumento(res, doc(nome = "Recibo 2a via"))).isEqualTo("Recibo 2a via")
    }

    @Test
    fun `titulo usa o nome quando nao vazio e o rotulo do tipo caso contrario`() {
        fun titulo(tipo: TipoDocumentoFerias, nome: String?) = TextosDocumentosFerias.tituloDocumento(res, doc(tipo, nome))
        assertThat(titulo(TipoDocumentoFerias.AVISO_FERIAS, "Meu aviso")).isEqualTo("Meu aviso")
        assertThat(titulo(TipoDocumentoFerias.AVISO_FERIAS, null)).isEqualTo("Aviso de férias")
        assertThat(titulo(TipoDocumentoFerias.RECIBO_FERIAS, "")).isEqualTo("Recibo de férias")
        assertThat(titulo(TipoDocumentoFerias.OUTRO, "   ")).isEqualTo("Outro")
    }

    @Test
    fun `detalhes sem nome nao repetem o tipo e terminam na data`() {
        assertThat(TextosDocumentosFerias.detalhesDocumento(res, doc())).isEqualTo("PDF · 18/10/2026")
        assertThat(TextosDocumentosFerias.detalhesDocumento(res, doc(mime = "image/jpeg")))
            .isEqualTo("Imagem · 18/10/2026")
    }

    @Test
    fun `detalhes com nome mostram tipo formato e data nessa ordem`() {
        assertThat(TextosDocumentosFerias.detalhesDocumento(res, doc(nome = "Recibo 2a via", tipo = TipoDocumentoFerias.RECIBO_FERIAS)))
            .isEqualTo("Recibo de férias · PDF · 18/10/2026")
    }

    @Test
    fun `descricao acessivel informa o formato e a data`() {
        val pdf = TextosDocumentosFerias.descricaoAcessivel(res, doc())
        val imagem = TextosDocumentosFerias.descricaoAcessivel(res, doc(mime = "image/jpeg"))
        assertThat(pdf).contains("PDF")
        assertThat(pdf).contains("18/10/2026")
        assertThat(imagem).contains("imagem")
        assertThat(imagem).doesNotContain("PDF")
    }

    @Test
    fun `confirmacao de excluir documento avisa que nao pode ser desfeita`() {
        val texto = TextosDocumentosFerias.confirmacaoExcluir(res, doc(nome = "Aviso final"))
        assertThat(texto).contains("Aviso final")
        assertThat(texto).contains("não pode ser desfeita")
    }

    @Test
    fun `confirmacao de excluir ferias sem documentos nao menciona documentos`() {
        val texto = TextosDocumentosFerias.confirmacaoExcluirFerias(res, 0)
        assertThat(texto.lowercase()).doesNotContain("documento")
        assertThat(texto).contains("não poderá ser recuperada")
    }

    @Test
    fun `confirmacao de excluir ferias com um documento fala no singular`() {
        val texto = TextosDocumentosFerias.confirmacaoExcluirFerias(res, 1)
        assertThat(texto).contains("1 documento")
        assertThat(texto).doesNotContain("1 documentos")
    }

    @Test
    fun `confirmacao de excluir ferias com varios documentos fala no plural`() {
        assertThat(TextosDocumentosFerias.confirmacaoExcluirFerias(res, 3)).contains("3 documentos")
    }

    @Test
    fun `titulo e mensagem vazia nao ficam em branco`() {
        assertThat(res.getString(TextosDocumentosFerias.TITULO_JANELA)).isNotEmpty()
        assertThat(res.getString(TextosDocumentosFerias.MENSAGEM_VAZIA)).isNotEmpty()
    }
}
