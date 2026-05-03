package br.com.tlmacedo.meuponto.domain.model.ocr

data class OcrResultado(
    val data: String?,
    val hora: String?,
    val nsr: String?,
    val textoOriginal: String,
    val confianca: Float,
    val valido: Boolean
)
