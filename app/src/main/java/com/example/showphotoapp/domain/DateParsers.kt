package com.example.showphotoapp.domain

import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField
import java.util.Locale

object DateParsers {
    private val exifFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)

    private val videoFormatter: DateTimeFormatter =
        DateTimeFormatterBuilder()
            .appendPattern("yyyyMMdd'T'HHmmss")
            .optionalStart()
            .appendFraction(ChronoField.MILLI_OF_SECOND, 1, 3, true)
            .optionalEnd()
            .optionalStart()
            .appendOffset("+HHMM", "Z")
            .optionalEnd()
            .toFormatter(Locale.US)

    fun parseExifDateTime(value: String?, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
        val cleaned = value?.trim().orEmpty()
        if (cleaned.isBlank() || cleaned.startsWith("0000:00:00")) {
            return null
        }
        return runCatching {
            LocalDateTime.parse(cleaned, exifFormatter).atZone(zoneId).toInstant().toEpochMilli()
        }.getOrNull()
    }

    fun parseVideoDateTime(value: String?, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
        val cleaned = value?.trim().orEmpty()
        if (cleaned.isBlank()) {
            return null
        }
        return runCatching {
            val parsed = videoFormatter.parse(cleaned)
            if (parsed.isSupported(ChronoField.OFFSET_SECONDS)) {
                OffsetDateTime.from(parsed).toInstant().toEpochMilli()
            } else {
                LocalDateTime.from(parsed).atZone(zoneId).toInstant().toEpochMilli()
            }
        }.getOrNull()
    }
}
