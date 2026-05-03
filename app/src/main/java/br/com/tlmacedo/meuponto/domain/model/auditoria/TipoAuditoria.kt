package br.com.tlmacedo.meuponto.domain.model.auditoria

/**
 * Tipos de eventos auditáveis do app.
 */
enum class TipoAuditoria {
    PONTO_CRIADO,
    PONTO_EDITADO,
    PONTO_EXCLUIDO,
    FOTO_ADICIONADA,
    FOTO_EDITADA,
    FOTO_REMOVIDA,
    OCR_PROCESSADO,
    OCR_APLICADO,
    OCR_EDITADO_MANUALMENTE,
    AUSENCIA_CRIADA,
    AUSENCIA_EDITADA,
    AUSENCIA_EXCLUIDA
}

