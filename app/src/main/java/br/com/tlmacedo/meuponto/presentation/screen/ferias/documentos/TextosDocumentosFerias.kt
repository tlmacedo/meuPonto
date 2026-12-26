// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/TextosDocumentosFerias.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.content.res.Resources
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.util.DateFormatters

/** Textos da janela de documentos das férias (puros, para testar sem Compose). */
object TextosDocumentosFerias {

    @StringRes
    val TITULO_JANELA: Int = R.string.ferias_docs_titulo

    /** Primeira linha da lista: o nome livre quando há, senão o rótulo do tipo. */
    fun tituloDocumento(doc: DocumentoFerias): String = doc.rotulo

    /**
     * Segunda linha: "tipo · formato · data" quando há nome livre; sem nome o tipo já é o título,
     * então fica "formato · data". A data vem por último e curta para nunca ser cortada.
     */
    fun detalhesDocumento(res: Resources, doc: DocumentoFerias): String {
        val formato = if (doc.ehPdf) "PDF" else res.getString(R.string.ferias_docs_formato_imagem)
        val data = doc.criadoEm.toLocalDate().format(DateFormatters.DATA)
        return if (doc.nome.isNullOrBlank()) "$formato · $data" else "${doc.tipo.rotulo} · $formato · $data"
    }

    /** Descrição para leitor de tela: nome, formato e data de inclusão. */
    fun descricaoAcessivel(res: Resources, doc: DocumentoFerias): String {
        val formato = if (doc.ehPdf) "PDF" else res.getString(R.string.ferias_docs_formato_imagem_leitor)
        val data = doc.criadoEm.toLocalDate().format(DateFormatters.DATA)
        return res.getString(R.string.ferias_docs_descricao, doc.rotulo, formato, data)
    }

    @StringRes
    val MENSAGEM_VAZIA: Int = R.string.ferias_docs_vazio

    fun confirmacaoExcluir(res: Resources, doc: DocumentoFerias): String =
        res.getString(R.string.ferias_docs_confirmar_excluir, doc.rotulo)

    /** Confirmação de excluir a férias, dizendo quantos documentos vão junto. */
    fun confirmacaoExcluirFerias(res: Resources, quantidade: Int): String {
        val base = res.getString(R.string.ferias_docs_excluir_ferias)
        if (quantidade <= 0) return base
        return res.getQuantityString(R.plurals.ferias_docs_excluir_ferias_anexos, formaPlural(quantidade), base, quantidade)
    }
}
