package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria

/** Rótulo da ação de auditoria (C-88): o domínio não conhece `R`. */
@StringRes
fun AcaoAuditoria.rotuloRes(): Int = when (this) {
    AcaoAuditoria.INSERT -> R.string.dom_auditoria_acao_insert
    AcaoAuditoria.UPDATE -> R.string.dom_auditoria_acao_update
    AcaoAuditoria.DELETE -> R.string.dom_auditoria_acao_delete
    AcaoAuditoria.SOFT_DELETE -> R.string.dom_auditoria_acao_soft_delete
    AcaoAuditoria.RESTORE -> R.string.dom_auditoria_acao_restore
    AcaoAuditoria.PERMANENT_DELETE -> R.string.dom_auditoria_acao_permanent_delete
}
