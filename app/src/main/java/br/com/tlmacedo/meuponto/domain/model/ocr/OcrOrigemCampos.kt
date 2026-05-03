package br.com.tlmacedo.meuponto.domain.model.ocr

/**
 * Controla quais campos foram preenchidos pelo OCR e ainda não foram editados.
 *
 * Regra:
 * - Se veio do OCR, mostra Sparkle.
 * - Se o usuário editar manualmente, o campo perde o Sparkle.
 */
data class OcrOrigemCampos(
    val dataPorOcr: Boolean = false,
    val horaPorOcr: Boolean = false,
    val nsrPorOcr: Boolean = false,
    val nomePorOcr: Boolean = false
) {
    fun removerOrigem(tipo: OcrCampoTipo): OcrOrigemCampos {
        return when (tipo) {
            OcrCampoTipo.DATA -> copy(dataPorOcr = false)
            OcrCampoTipo.HORA -> copy(horaPorOcr = false)
            OcrCampoTipo.NSR -> copy(nsrPorOcr = false)
            OcrCampoTipo.NOME_TRABALHADOR -> copy(nomePorOcr = false)
            else -> this
        }
    }
}

