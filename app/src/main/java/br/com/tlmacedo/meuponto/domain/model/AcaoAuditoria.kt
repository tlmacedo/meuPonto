// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/AcaoAuditoria.kt
package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Enum representando as ações de auditoria.
 *
 * A constante é a própria chave do rótulo (C-88): a tela lê `rotuloRes()` e a descrição padrão do registro
 * ([AuditLog.descricaoPadrao]) leva a ação como argumento. O banco grava só o `name`.
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 11.0.0 - Adicionadas ações de soft delete
 */
enum class AcaoAuditoria : ChaveTexto {
    INSERT,
    UPDATE,
    DELETE,
    SOFT_DELETE,
    RESTORE,
    PERMANENT_DELETE;

    companion object {
        fun fromString(value: String): AcaoAuditoria {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: INSERT
        }
    }
}
