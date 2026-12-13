package br.com.tlmacedo.meuponto.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DiaDoComprovanteTest {

    private val tela = LocalDate.of(2026, 12, 13)

    @Test
    fun `mesmo ano mostra dia e mes, outro ano mostra o ano`() {
        assertEquals("09/12", diaMes(LocalDate.of(2026, 12, 9), tela))
        assertEquals("13/12/2025", diaMes(LocalDate.of(2025, 12, 13), tela))
    }
}
