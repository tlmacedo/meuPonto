package br.com.tlmacedo.meuponto.util.helper

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class DateTimeExtensionsTest {

    @Test
    fun `formatarCompleto deve usar locale pt BR e capitalizar dia da semana`() {
        val data = LocalDate.of(2026, 2, 12)

        assertEquals("Quinta-feira, 12 de fevereiro", data.formatarCompleto())
    }

    @Test
    fun `formatarMesAno deve usar mes por extenso capitalizado`() {
        val data = LocalDate.of(2026, 2, 12)

        assertEquals("Fevereiro de 2026", data.formatarMesAno())
    }

    @Test
    fun `formatadores numericos devem usar padrao do app`() {
        assertEquals("12/02/2026", LocalDate.of(2026, 2, 12).formatarCurto())
        assertEquals("08:05", LocalTime.of(8, 5).formatarHora())
        assertEquals("08:05:30", LocalTime.of(8, 5, 30).formatarHoraCompleta())
        assertEquals(
            "12/02/2026 08:05:00",
            LocalDateTime.of(2026, 2, 12, 8, 5).formatarDataHora()
        )
    }

    @Test
    fun `primeiroDiaDoMes e ultimoDiaDoMes devem respeitar ano bissexto`() {
        val data = LocalDate.of(2024, 2, 15)

        assertEquals(LocalDate.of(2024, 2, 1), data.primeiroDiaDoMes())
        assertEquals(LocalDate.of(2024, 2, 29), data.ultimoDiaDoMes())
    }

    @Test
    fun `conversao de DatePicker deve preservar data em UTC`() {
        val data = LocalDate.of(2026, 5, 18)
        val millis = data.toDatePickerMillis()

        assertEquals(data, millis.toLocalDateFromDatePicker())
    }
}
