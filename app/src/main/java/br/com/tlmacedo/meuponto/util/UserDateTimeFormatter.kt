package br.com.tlmacedo.meuponto.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formata datas destinadas à interface sem alterar o formato persistido. */
object UserDateTimeFormatter {
    private val locale = Locale.forLanguageTag("pt-BR")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", locale)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss", locale)
    private val dateTimeWithoutSecondsFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", locale)
    private val sqlDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", locale)

    const val UNAVAILABLE = "—"

    fun formatDate(value: LocalDate?): String = value?.format(dateFormatter) ?: UNAVAILABLE

    fun formatDateTime(value: LocalDateTime?): String =
        value?.format(dateTimeFormatter) ?: UNAVAILABLE

    fun formatDateTime(
        value: Instant?,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = value?.atZone(zoneId)?.format(dateTimeFormatter) ?: UNAVAILABLE

    fun formatDateTime(
        epochMillis: Long?,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = epochMillis?.let { formatDateTime(Instant.ofEpochMilli(it), zoneId) } ?: UNAVAILABLE

    /**
     * Aceita os formatos remotos usados pelo Backend e os LocalDateTime legados do Mobile.
     * Valores com zona são convertidos para [zoneId]; valores sem zona não sofrem deslocamento.
     */
    fun formatRemote(
        value: String?,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val raw = value?.trim().orEmpty()
        if (raw.isEmpty()) return UNAVAILABLE

        runCatching { Instant.parse(raw) }
            .getOrNull()
            ?.let { return formatDateTime(it, zoneId) }
        runCatching { OffsetDateTime.parse(raw) }
            .getOrNull()
            ?.let { return it.atZoneSameInstant(zoneId).format(dateTimeFormatter) }
        runCatching { ZonedDateTime.parse(raw) }
            .getOrNull()
            ?.let { return it.withZoneSameInstant(zoneId).format(dateTimeFormatter) }
        runCatching { LocalDateTime.parse(raw) }
            .getOrNull()
            ?.let { return formatDateTime(it) }
        runCatching { LocalDateTime.parse(raw, sqlDateTimeFormatter) }
            .getOrNull()
            ?.let { return formatDateTime(it) }
        runCatching { LocalDateTime.parse(raw, dateTimeFormatter) }
            .getOrNull()
            ?.let { return formatDateTime(it) }
        runCatching { LocalDateTime.parse(raw, dateTimeWithoutSecondsFormatter) }
            .getOrNull()
            ?.let { return formatDateTime(it) }
        runCatching { LocalDate.parse(raw) }
            .getOrNull()
            ?.let { return formatDate(it) }
        runCatching { LocalDate.parse(raw, dateFormatter) }
            .getOrNull()
            ?.let { return formatDate(it) }

        return UNAVAILABLE
    }
}
