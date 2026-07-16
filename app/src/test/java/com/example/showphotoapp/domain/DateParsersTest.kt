package com.example.showphotoapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class DateParsersTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun parsesExifDateTime() {
        val actual = DateParsers.parseExifDateTime("2020:07:15 08:30:00", zone)
        val expected = LocalDateTime.of(2020, 7, 15, 8, 30)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, actual)
    }

    @Test
    fun rejectsEmptyExifDateTime() {
        assertNull(DateParsers.parseExifDateTime("0000:00:00 00:00:00", zone))
    }

    @Test
    fun parsesUtcVideoDateTime() {
        val actual = DateParsers.parseVideoDateTime("20200715T003000Z", zone)
        assertEquals(Instant.parse("2020-07-15T00:30:00Z").toEpochMilli(), actual)
    }
}
