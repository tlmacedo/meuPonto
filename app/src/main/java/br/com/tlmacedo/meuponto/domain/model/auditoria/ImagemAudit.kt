package br.com.tlmacedo.meuponto.domain.model.auditoria

data class ImagemAudit(
    val originalPath: String,
    val editedPath: String?,
    val edited: Boolean,
    val timestamp: Long
)
