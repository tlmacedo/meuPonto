package br.com.tlmacedo.meuponto.domain.model.ocr

/**
 * Resultado consolidado do OCR.
 *
 * Mantém os campos detectados de forma estruturada para permitir:
 * - preenchimento automático;
 * - exibição do ícone Sparkle por campo;
 * - auditoria;
 * - comparação entre valor OCR e valor editado manualmente.
 */
data class OcrResultadoProfissional(
    val campos: List<OcrCampoDetectado>,
    val textoCompleto: String,
    val confiancaGeral: Float
) {
    val data: String?
        get() = campo(OcrCampoTipo.DATA)?.valor

    val hora: String?
        get() = campo(OcrCampoTipo.HORA)?.valor

    val nsr: String?
        get() = campo(OcrCampoTipo.NSR)?.valor

    val nomeTrabalhador: String?
        get() = campo(OcrCampoTipo.NOME_TRABALHADOR)?.valor

    val isConfiavel: Boolean
        get() = confiancaGeral >= 0.70f &&
                data != null &&
                hora != null &&
                nsr != null

    fun campo(tipo: OcrCampoTipo): OcrCampoDetectado? =
        campos
            .filter { it.tipo == tipo }
            .maxByOrNull { it.confianca }
}

