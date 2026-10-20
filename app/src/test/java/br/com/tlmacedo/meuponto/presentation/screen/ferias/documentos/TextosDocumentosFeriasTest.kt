package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime

class TextosDocumentosFeriasTest {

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
    fun `linha do documento sem nome usa o rotulo do tipo e a data`() {
        assertThat(TextosDocumentosFerias.linhaDocumento(doc()))
            .isEqualTo("Aviso de férias · 18/10/2026")
    }

    @Test
    fun `linha do documento com nome usa o nome livre e a data`() {
        assertThat(TextosDocumentosFerias.linhaDocumento(doc(nome = "Recibo 2a via")))
            .isEqualTo("Recibo 2a via · 18/10/2026")
    }

    @Test
    fun `descricao acessivel informa o formato e a data`() {
        val pdf = TextosDocumentosFerias.descricaoAcessivel(doc())
        val imagem = TextosDocumentosFerias.descricaoAcessivel(doc(mime = "image/jpeg"))
        assertThat(pdf).contains("PDF")
        assertThat(pdf).contains("18/10/2026")
        assertThat(imagem).contains("imagem")
        assertThat(imagem).doesNotContain("PDF")
    }

    @Test
    fun `confirmacao de excluir documento avisa que nao pode ser desfeita`() {
        val texto = TextosDocumentosFerias.confirmacaoExcluir(doc(nome = "Aviso final"))
        assertThat(texto).contains("Aviso final")
        assertThat(texto).contains("não pode ser desfeita")
    }

    @Test
    fun `confirmacao de excluir ferias sem documentos nao menciona documentos`() {
        val texto = TextosDocumentosFerias.confirmacaoExcluirFerias(0)
        assertThat(texto.lowercase()).doesNotContain("documento")
        assertThat(texto).contains("não poderá ser recuperada")
    }

    @Test
    fun `confirmacao de excluir ferias com um documento fala no singular`() {
        val texto = TextosDocumentosFerias.confirmacaoExcluirFerias(1)
        assertThat(texto).contains("1 documento")
        assertThat(texto).doesNotContain("1 documentos")
    }

    @Test
    fun `confirmacao de excluir ferias com varios documentos fala no plural`() {
        assertThat(TextosDocumentosFerias.confirmacaoExcluirFerias(3)).contains("3 documentos")
    }

    @Test
    fun `titulo e mensagem vazia nao ficam em branco`() {
        assertThat(TextosDocumentosFerias.tituloJanela()).isNotEmpty()
        assertThat(TextosDocumentosFerias.mensagemVazia()).isNotEmpty()
    }
}
