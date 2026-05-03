package br.com.tlmacedo.meuponto.domain.model.ocr

/**
 * Campo individual detectado no OCR.
 *
 * @property tipo Campo reconhecido.
 * @property valor Valor normalizado para uso no app.
 * @property textoOriginal Trecho bruto reconhecido pelo OCR.
 * @property confianca Confiança entre 0f e 1f.
 * @property boundingBox Região aproximada na imagem.
 */
data class OcrCampoDetectado(
    val tipo: OcrCampoTipo,
    val valor: String,
    val textoOriginal: String,
    val confianca: Float,
    val boundingBox: OcrBoundingBox? = null
)

