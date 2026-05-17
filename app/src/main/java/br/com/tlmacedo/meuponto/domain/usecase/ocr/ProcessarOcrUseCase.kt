// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ocr/ProcessarOcrUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ocr

import br.com.tlmacedo.meuponto.domain.model.ocr.OcrResultado
import java.util.regex.Pattern

class ProcessarOcrUseCase {

    fun executar(texto: String): OcrResultado {
        val textoNormalizado = texto.uppercase()

        val data = extrair("""\b\d{2}/\d{2}/\d{4}\b""", textoNormalizado)
        val hora = extrair("""\b\d{2}:\d{2}\b""", textoNormalizado)
        val nsr = extrairNsr(textoNormalizado)

        val confianca = calcularConfianca(data, hora, nsr)

        return OcrResultado(
            data,
            hora,
            nsr,
            texto,
            confianca,
            confianca >= 0.65f
        )
    }

    private fun extrair(regex: String, texto: String): String? {
        val matcher = Pattern.compile(regex).matcher(texto)
        return if (matcher.find()) matcher.group() else null
    }

    private fun extrairNsr(texto: String): String? {
        val regex = Pattern.compile("""NSR\s*[:\-]?\s*(\d{3,12})""")
        val matcher = regex.matcher(texto)
        return if (matcher.find()) matcher.group(1) else null
    }

    private fun calcularConfianca(data: String?, hora: String?, nsr: String?): Float {
        var score = 0f
        if (data != null) score += 0.3f
        if (hora != null) score += 0.3f
        if (nsr != null) score += 0.4f
        return score
    }
}
