// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/TextosDocumentosFerias.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.util.DateFormatters

/** Textos da janela de documentos das férias (puros, para testar sem Compose). */
object TextosDocumentosFerias {

    fun tituloJanela(): String = "Documentos das férias"

    /** Primeira linha da lista: o nome livre quando há, senão o rótulo do tipo. */
    fun tituloDocumento(doc: DocumentoFerias): String = doc.rotulo

    /**
     * Segunda linha: "tipo · formato · data" quando há nome livre; sem nome o tipo já é o título,
     * então fica "formato · data". A data vem por último e curta para nunca ser cortada.
     */
    fun detalhesDocumento(doc: DocumentoFerias): String {
        val formato = if (doc.ehPdf) "PDF" else "Imagem"
        val data = doc.criadoEm.toLocalDate().format(DateFormatters.DATA)
        return if (doc.nome.isNullOrBlank()) "$formato · $data" else "${doc.tipo.rotulo} · $formato · $data"
    }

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
