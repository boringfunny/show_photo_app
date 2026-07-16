package com.example.showphotoapp.domain

import com.example.showphotoapp.data.AppSettings
import com.example.showphotoapp.data.DateSource
import com.example.showphotoapp.data.MediaEntry
import com.example.showphotoapp.data.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class SlideshowLogicTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun detectsCrossMidnightSleepWindow() {
        val settings = AppSettings(
            sleepEnabled = true,
            sleepStart = LocalTime.of(23, 0),
            sleepEnd = LocalTime.of(7, 0)
        )
        assertTrue(SlideshowLogic.isSleeping(LocalTime.of(23, 30), settings))
        assertTrue(SlideshowLogic.isSleeping(LocalTime.of(6, 59), settings))
        assertFalse(SlideshowLogic.isSleeping(LocalTime.of(12, 0), settings))
    }

    @Test
    fun putsAnniversaryItemsFirst() {
        val today = LocalDate.of(2026, 7, 15)
        val oldToday = media("old", LocalDateTime.of(2020, 7, 15, 8, 0))
        val currentYearToday = media("current", LocalDateTime.of(2026, 7, 15, 8, 0))
        val otherDay = media("other", LocalDateTime.of(2020, 7, 16, 8, 0))

        val queue = SlideshowLogic.buildQueue(
            media = listOf(otherDay, currentYearToday, oldToday),
            today = today,
            zoneId = zone,
            shuffle = false
        )

        assertEquals("old", queue.first().uriString)
    }

    private fun media(uri: String, captured: LocalDateTime): MediaEntry {
        return MediaEntry(
            uriString = uri,
            displayName = "$uri.jpg",
            mimeType = "image/jpeg",
            mediaType = MediaType.Photo,
            captureEpochMillis = captured.atZone(zone).toInstant().toEpochMilli(),
            dateSource = DateSource.Exif,
            lastModifiedEpochMillis = null
        )
    }
}
