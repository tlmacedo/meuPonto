package br.com.tlmacedo.meuponto.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class UserDateTimeFormatterTest {
    private val manaus = ZoneId.of("America/Manaus")

    @Test
    fun `converte instant UTC para o fuso informado incluindo mudanca de dia`() {
        assertEquals(
            "17/07/2026 21:22:20",
            UserDateTimeFormatter.formatRemote("2026-07-18T01:22:20.175107Z", manaus),
        )
    }

    @Test
    fun `aceita offset local datetime data e epoch`() {
        assertEquals(
            "17/07/2026 21:22:20",
            UserDateTimeFormatter.formatRemote("2026-07-17T22:22:20-03:00", manaus),
        )
        assertEquals(
            "18/07/2026 01:22:20",
            UserDateTimeFormatter.formatRemote("2026-07-18T01:22:20.175107"),
        )
        assertEquals("18/07/2026", UserDateTimeFormatter.formatRemote("2026-07-18"))
        assertEquals(
            "17/07/2026 21:22:20",
            UserDateTimeFormatter.formatDateTime(Instant.parse("2026-07-18T01:22:20Z"), manaus),
        )
        assertEquals(
            "17/07/2026 21:22:20",
            UserDateTimeFormatter.formatDateTime(
                Instant.parse("2026-07-18T01:22:20Z").toEpochMilli(), manaus
            ),
        )
        assertEquals(
            "18/07/2026 01:22:20",
            UserDateTimeFormatter.formatRemote("2026-07-18 01:22:20")
        )
        assertEquals("18/07/2026 01:22:00", UserDateTimeFormatter.formatRemote("18/07/2026 01:22"))
    }

    @Test
    fun `formata tipos locais e oculta valor invalido`() {
        assertEquals("18/07/2026", UserDateTimeFormatter.formatDate(LocalDate.of(2026, 7, 18)))
        assertEquals(
            "18/07/2026 01:02:03",
            UserDateTimeFormatter.formatDateTime(LocalDateTime.of(2026, 7, 18, 1, 2, 3)),
        )
        assertEquals("—", UserDateTimeFormatter.formatRemote("data-invalida"))
        assertEquals("—", UserDateTimeFormatter.formatRemote(null))
    }
}
