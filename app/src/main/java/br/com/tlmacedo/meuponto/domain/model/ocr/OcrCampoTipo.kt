package br.com.tlmacedo.meuponto.domain.model.ocr

/**
 * Tipos de campos relevantes que podem ser extraídos de um comprovante via OCR.
 */
enum class OcrCampoTipo {
    DATA,
    HORA,
    NSR,
    NOME_TRABALHADOR,
    CNPJ,
    TEXTO_GERAL
}

