package br.com.tlmacedo.meuponto.domain.model.ocr

/**
 * Representa a posição aproximada de um campo detectado na imagem.
 *
 * Os valores são mantidos simples para evitar dependência de Android Rect
 * dentro da camada de domínio.
 */
data class OcrBoundingBox(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

