package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias

/** Rótulo do tipo de documento das férias, no idioma do app (C-88). Só as telas leem. */
@StringRes
fun TipoDocumentoFerias.rotuloRes(): Int = when (this) {
    TipoDocumentoFerias.AVISO_FERIAS -> R.string.dom_ferias_doc_tipo_aviso
    TipoDocumentoFerias.RECIBO_FERIAS -> R.string.dom_ferias_doc_tipo_recibo
    TipoDocumentoFerias.OUTRO -> R.string.dom_ferias_doc_tipo_outro
}
