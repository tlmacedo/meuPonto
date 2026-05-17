// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ocr/ExtrairCamposOcrUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ocr

import br.com.tlmacedo.meuponto.domain.model.ocr.OcrCampoDetectado
import br.com.tlmacedo.meuponto.domain.model.ocr.OcrCampoTipo
import br.com.tlmacedo.meuponto.domain.model.ocr.OcrResultadoProfissional
import javax.inject.Inject

/**
 * Extrai campos importantes de um texto de comprovante de ponto.
 *
 * Esta classe fica no domínio porque contém regra de negócio:
 * o que é relevante para o MeuPonto, e não como o ML Kit lê a imagem.
 */
class ExtrairCamposOcrUseCase @Inject constructor(
    private val normalizarTextoOcrUseCase: NormalizarTextoOcrUseCase
) {

    operator fun invoke(textoBruto: String): OcrResultadoProfissional {
        val texto = normalizarTextoOcrUseCase(textoBruto)

        val campos = buildList {
            extrairData(texto)?.let { add(it) }
            extrairHora(texto)?.let { add(it) }
            extrairNsr(texto)?.let { add(it) }
            extrairNomeTrabalhador(texto)?.let { add(it) }
            extrairCnpj(texto)?.let { add(it) }
        }

        val confiancaGeral = calcularConfianca(campos)

        return OcrResultadoProfissional(
            campos = campos,
            textoCompleto = textoBruto,
            confiancaGeral = confiancaGeral
        )
    }

    private fun extrairData(texto: String): OcrCampoDetectado? {
        val regex = Regex("""\b(\d{2}/\d{2}/\d{4})\b""")
        val match = regex.find(texto) ?: return null

        return OcrCampoDetectado(
            tipo = OcrCampoTipo.DATA,
            valor = match.groupValues[1],
            textoOriginal = match.value,
            confianca = 0.92f
        )
    }

    private fun extrairHora(texto: String): OcrCampoDetectado? {
        val regex = Regex("""\b([0-2]\d:[0-5]\d)\b""")
        val match = regex.find(texto) ?: return null

        return OcrCampoDetectado(
            tipo = OcrCampoTipo.HORA,
            valor = match.groupValues[1],
            textoOriginal = match.value,
            confianca = 0.90f
        )
    }

    private fun extrairNsr(texto: String): OcrCampoDetectado? {
        val padroes = listOf(
            Regex("""\bNSR\s*[:\-]?\s*(\d{3,12})\b"""),
            Regex("""\bN\.?\s*S\.?\s*R\.?\s*[:\-]?\s*(\d{3,12})\b"""),
            Regex("""\bN[°º]?\s*NSR\s*[:\-]?\s*(\d{3,12})\b"""),
            Regex("""\bN[ÚU]MERO\s+SEQUENCIAL\s+DE\s+REGISTRO\s*[:\-]?\s*(\d{3,12})\b"""),
            Regex("""\bREGISTRO\s*[:\-]?\s*(\d{3,12})\b""")
        )

        for (regex in padroes) {
            val match = regex.find(texto) ?: continue
            val nsr = match.groupValues[1].filter { it.isDigit() }

            if (nsr.length in 3..12) {
                return OcrCampoDetectado(
                    tipo = OcrCampoTipo.NSR,
                    valor = nsr,
                    textoOriginal = match.value,
                    confianca = 0.95f
                )
            }
        }

        return null
    }

    private fun extrairNomeTrabalhador(texto: String): OcrCampoDetectado? {
        val padroes = listOf(
            Regex("""\bNOME\s*[:\-]?\s*([A-ZÀ-Ú ]{5,80})"""),
            Regex("""\bTRABALHADOR\s*[:\-]?\s*([A-ZÀ-Ú ]{5,80})"""),
            Regex("""\bEMPREGADO\s*[:\-]?\s*([A-ZÀ-Ú ]{5,80})""")
        )

        for (regex in padroes) {
            val match = regex.find(texto) ?: continue
            val nome = match.groupValues[1]
                .lineSequence()
                .firstOrNull()
                ?.trim()
                ?.take(80)
                ?: continue

            return OcrCampoDetectado(
                tipo = OcrCampoTipo.NOME_TRABALHADOR,
                valor = nome,
                textoOriginal = match.value,
                confianca = 0.72f
            )
        }

        return null
    }

    private fun extrairCnpj(texto: String): OcrCampoDetectado? {
        val regex = Regex("""\b(\d{2}\.?\d{3}\.?\d{3}/?\d{4}-?\d{2})\b""")
        val match = regex.find(texto) ?: return null

        return OcrCampoDetectado(
            tipo = OcrCampoTipo.CNPJ,
            valor = match.groupValues[1].filter { it.isDigit() },
            textoOriginal = match.value,
            confianca = 0.85f
        )
    }

    /**
     * Peso maior para NSR porque ele é uma evidência forte de comprovante único.
     */
    private fun calcularConfianca(campos: List<OcrCampoDetectado>): Float {
        var score = 0f

        if (campos.any { it.tipo == OcrCampoTipo.DATA }) score += 0.25f
        if (campos.any { it.tipo == OcrCampoTipo.HORA }) score += 0.25f
        if (campos.any { it.tipo == OcrCampoTipo.NSR }) score += 0.35f
        if (campos.any { it.tipo == OcrCampoTipo.NOME_TRABALHADOR }) score += 0.10f
        if (campos.any { it.tipo == OcrCampoTipo.CNPJ }) score += 0.05f

        return score.coerceIn(0f, 1f)
    }
}

