package br.com.tlmacedo.meuponto.domain.usecase.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizarTextoOcrUseCaseTest {

    private val useCase = NormalizarTextoOcrUseCase()

    @Test
    fun `invoke deve normalizar marcadores comuns de NSR`() {
        assertEquals("NSR 123", useCase("n5r 123"))
        assertEquals("NSR 123", useCase("N S R 123"))
        assertEquals("NSR 123", useCase("N.S.R 123"))
    }

    @Test
    fun `invoke deve corrigir caracteres parecidos apenas entre digitos`() {
        assertEquals("NSR 101", useCase("nsr 1O1"))
        assertEquals("CODIGO A0O", useCase("codigo A0O"))
        assertEquals("123", useCase("1I3"))
        assertEquals("121", useCase("1L1"))
    }

    @Test
    fun `invoke deve compactar espacos horizontais e preservar quebras de linha`() {
        val texto = " nome:   Maria\nnsr:\t 123 "

        assertEquals("NOME: MARIA\nNSR: 123", useCase(texto))
    }
}
