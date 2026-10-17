package br.com.tlmacedo.meuponto.util.helper

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PickerDataExtensionsTest {

    private val hoje = LocalDate.of(2026, 10, 17)

    @Test
    fun `campo vazio abre o calendario em hoje`() {
        val vazio: LocalDate? = null
        assertEquals(hoje.toDatePickerMillis(), vazio.paraDatePickerMillisOuHoje(hoje))
    }

    @Test
    fun `campo preenchido abre o calendario na data do campo`() {
        val data: LocalDate? = LocalDate.of(2025, 3, 1)
        assertEquals(LocalDate.of(2025, 3, 1).toDatePickerMillis(), data.paraDatePickerMillisOuHoje(hoje))
    }
}
