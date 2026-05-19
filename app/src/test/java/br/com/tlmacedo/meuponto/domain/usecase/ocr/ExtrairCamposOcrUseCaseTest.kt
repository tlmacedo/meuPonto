package br.com.tlmacedo.meuponto.domain.usecase.ocr

import br.com.tlmacedo.meuponto.domain.model.ocr.OcrCampoTipo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtrairCamposOcrUseCaseTest {

    private val useCase = ExtrairCamposOcrUseCase(NormalizarTextoOcrUseCase())

    @Test
    fun `invoke deve extrair campos principais de comprovante`() {
        val resultado = useCase(
            """
            Comprovante de Registro de Ponto
            Nome: Maria da Silva
            CNPJ 11.222.333/0001-81
            Data 18/05/2026
            Hora 08:03
            N5R: 12345
            """.trimIndent()
        )

        assertEquals("18/05/2026", resultado.data)
        assertEquals("08:03", resultado.hora)
        assertEquals("12345", resultado.nsr)
        assertEquals("MARIA DA SILVA", resultado.nomeTrabalhador)
        assertEquals("11222333000181", resultado.campo(OcrCampoTipo.CNPJ)?.valor)
        assertEquals(1.0f, resultado.confiancaGeral, 0.0001f)
        assertTrue(resultado.isConfiavel)
    }

    @Test
    fun `invoke deve aceitar padrao Registro como fallback de NSR`() {
        val resultado = useCase("18/05/2026 08:03 Registro: 000987")

        assertEquals("000987", resultado.nsr)
        assertEquals(0.85f, resultado.confiancaGeral, 0.0001f)
        assertTrue(resultado.isConfiavel)
    }

    @Test
    fun `invoke deve retornar baixa confianca quando faltam data hora e NSR`() {
        val resultado = useCase("Texto solto sem dados estruturados")

        assertTrue(resultado.campos.isEmpty())
        assertEquals(0f, resultado.confiancaGeral, 0.0001f)
        assertFalse(resultado.isConfiavel)
    }

    @Test
    fun `campo deve retornar maior confianca quando houver duplicidade do mesmo tipo`() {
        val resultado = useCase("Data 18/05/2026 Hora 08:03 NSR 123 Nome: Maria Silva")

        assertEquals(OcrCampoTipo.NSR, resultado.campo(OcrCampoTipo.NSR)?.tipo)
        assertEquals("123", resultado.campo(OcrCampoTipo.NSR)?.valor)
    }
}
