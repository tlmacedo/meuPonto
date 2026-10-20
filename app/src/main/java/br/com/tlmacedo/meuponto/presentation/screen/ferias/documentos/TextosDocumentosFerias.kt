// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/TextosDocumentosFerias.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.util.DateFormatters

/** Textos da janela de documentos das férias (puros, para testar sem Compose). */
object TextosDocumentosFerias {

    fun tituloJanela(): String = "Documentos das férias"

    /** "Aviso de férias · 18/10/2026" ou "<nome> · 18/10/2026". */
    fun linhaDocumento(doc: DocumentoFerias): String =
        "${doc.rotulo} · ${doc.criadoEm.toLocalDate().format(DateFormatters.DATA)}"

    /** Descrição para leitor de tela: nome, formato e data de inclusão. */
    fun descricaoAcessivel(doc: DocumentoFerias): String {
        val formato = if (doc.ehPdf) "PDF" else "imagem"
        val data = doc.criadoEm.toLocalDate().format(DateFormatters.DATA)
        return "${doc.rotulo}, $formato, incluído em $data. Toque para abrir."
    }

    fun mensagemVazia(): String =
        "Nenhum documento ainda. Adicione o aviso ou o recibo de férias."

    fun confirmacaoExcluir(doc: DocumentoFerias): String =
        "Excluir \"${doc.rotulo}\"? Esta ação não pode ser desfeita."

    /** Confirmação de excluir a férias, dizendo quantos documentos vão junto. */
    fun confirmacaoExcluirFerias(quantidade: Int): String {
        val base = "Esta férias será excluída permanentemente e não poderá ser recuperada."
        return when {
            quantidade <= 0 -> base
            quantidade == 1 -> "$base 1 documento anexado também será excluído."
            else -> "$base $quantidade documentos anexados também serão excluídos."
        }
    }
}
