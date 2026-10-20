package br.com.tlmacedo.meuponto.domain.model.ferias

import java.time.LocalDateTime

/** Tipo de um documento anexado às férias. */
enum class TipoDocumentoFerias(val rotulo: String) {
    AVISO_FERIAS("Aviso de férias"),
    RECIBO_FERIAS("Recibo de férias"),
    OUTRO("Outro")
}

/**
 * Documento (imagem ou PDF) anexado a uma ausência de férias.
 * [arquivoPath] é relativo a `filesDir/comprovantes`.
 */
data class DocumentoFerias(
    val id: Long = 0,
    val ausenciaId: Long,
    val tipo: TipoDocumentoFerias,
    val nome: String?,
    val arquivoPath: String,
    val mimeType: String,
    val tamanhoBytes: Long,
    val hash: String?,
    val criadoEm: LocalDateTime = LocalDateTime.now()
) {
    val ehPdf: Boolean get() = mimeType == "application/pdf"

    /** Nome livre quando informado; senão o rótulo do tipo. */
    val rotulo: String get() = nome?.takeIf { it.isNotBlank() } ?: tipo.rotulo
}
