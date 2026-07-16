package com.example.showphotoapp.domain

import com.example.showphotoapp.data.AppSettings
import com.example.showphotoapp.data.MediaEntry
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

object SlideshowLogic {
    fun isSleeping(now: LocalTime, settings: AppSettings): Boolean {
        if (!settings.sleepEnabled || settings.sleepStart == settings.sleepEnd) {
            return false
        }
        return if (settings.sleepStart < settings.sleepEnd) {
            now >= settings.sleepStart && now < settings.sleepEnd
        } else {
            now >= settings.sleepStart || now < settings.sleepEnd
        }
    }

    fun buildQueue(
        media: List<MediaEntry>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        shuffle: Boolean,
        random: Random = Random.Default
    ): List<MediaEntry> {
        val visible = media.filterNot { it.hidden }
        val anniversary = visible
            .filter { entry ->
                val captured = entry.captureEpochMillis?.toLocalDate(zoneId)
                captured != null &&
                    captured.month == today.month &&
                    captured.dayOfMonth == today.dayOfMonth &&
                    captured.year < today.year
            }
            .sortedWith(
                compareByDescending<MediaEntry> { it.favorite }
                    .thenByDescending { it.captureEpochMillis ?: Long.MIN_VALUE }
            )

        val anniversaryUris = anniversary.mapTo(mutableSetOf()) { it.uriString }
        val normal = visible.filterNot { it.uriString in anniversaryUris }
        val normalOrdered = if (shuffle) normal.shuffled(random) else normal.sortedBy { it.displayName.lowercase() }
        return anniversary + normalOrdered
    }

    private fun Long.toLocalDate(zoneId: ZoneId): LocalDate {
        return Instant.ofEpochMilli(this).atZone(zoneId).toLocalDate()
    }
}
