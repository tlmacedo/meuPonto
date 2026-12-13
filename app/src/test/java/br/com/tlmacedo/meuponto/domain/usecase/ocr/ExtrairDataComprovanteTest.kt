package br.com.tlmacedo.meuponto.domain.usecase.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ExtrairDataComprovanteTest {

    private val hoje = LocalDate.of(2026, 12, 13)

    private fun extrair(texto: String) = extrairDataComprovante(texto, hoje)

    @Test
    fun `le a data passada nos tres formatos`() {
        val esperada = LocalDate.of(2026, 12, 9)
        assertEquals(esperada, extrair("DATA: 09/12/2026 HORA: 22:17"))
        assertEquals(esperada, extrair("09-12-2026"))
        assertEquals(esperada, extrair("DATA 09/12/26"))
    }

    @Test
    fun `devolve a data futura quando e a unica, para o app avisar`() {
        assertEquals(LocalDate.of(2026, 12, 20), extrair("DATA: 20/12/2026"))
    }

    @Test
    fun `prefere a data passada a uma futura`() {
        assertEquals(LocalDate.of(2026, 12, 9), extrair("VALIDADE 01/01/2027 DATA 09/12/2026"))
    }

    @Test
    fun `ignora data antiga demais, invalida ou ausente`() {
        assertNull(extrair("ADMISSAO 01/02/2010"))
        assertNull(extrair("31/13/2026"))
        assertNull(extrair("HORA: 22:17"))
    }
}
