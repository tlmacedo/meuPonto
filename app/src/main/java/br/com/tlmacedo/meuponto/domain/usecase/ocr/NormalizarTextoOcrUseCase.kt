// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ocr/NormalizarTextoOcrUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ocr

import javax.inject.Inject

/**
 * Normaliza erros comuns de OCR antes das extrações.
 *
 * Importante:
 * não transforma o texto inteiro de forma agressiva demais para evitar
 * corromper nomes próprios. As correções fortes ficam restritas a padrões.
 */
class NormalizarTextoOcrUseCase @Inject constructor() {

    operator fun invoke(texto: String): String {
        return texto
            .uppercase()
            .replace("N5R", "NSR")
            .replace("N S R", "NSR")
            .replace("N.S.R", "NSR")
            .replace("Nº", "N°")
            .replace(Regex("""(?<=\d)O(?=\d)"""), "0")
            .replace(Regex("""(?<=\d)I(?=\d)"""), "1")
            .replace(Regex("""(?<=\d)L(?=\d)"""), "1")
            .replace(Regex("""[ \t]+"""), " ")
            .trim()
    }
}

