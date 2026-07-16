package com.example.showphotoapp.data

import android.content.Context
import java.time.LocalTime

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("photo_frame_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        return AppSettings(
            folderUri = prefs.getString(KEY_FOLDER_URI, null),
            intervalSeconds = prefs.getInt(KEY_INTERVAL, 30).coerceIn(5, 3600),
            transitionStyle = enumValueOrDefault(
                prefs.getString(KEY_TRANSITION, null),
                TransitionStyle.Random
            ),
            sleepEnabled = prefs.getBoolean(KEY_SLEEP_ENABLED, true),
            sleepStart = parseTime(prefs.getString(KEY_SLEEP_START, null), LocalTime.of(23, 0)),
            sleepEnd = parseTime(prefs.getString(KEY_SLEEP_END, null), LocalTime.of(7, 0)),
            shuffle = prefs.getBoolean(KEY_SHUFFLE, true),
            showClock = prefs.getBoolean(KEY_SHOW_CLOCK, true),
            mutedVideo = prefs.getBoolean(KEY_MUTED_VIDEO, true),
            fitMode = enumValueOrDefault(prefs.getString(KEY_FIT_MODE, null), FitMode.Fill),
            dimOverlay = prefs.getFloat(KEY_DIM_OVERLAY, 0f).coerceIn(0f, 0.85f),
            videoMaxSeconds = prefs.getInt(KEY_VIDEO_MAX, 90).coerceIn(5, 3600)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_FOLDER_URI, settings.folderUri)
            .putInt(KEY_INTERVAL, settings.intervalSeconds)
            .putString(KEY_TRANSITION, settings.transitionStyle.name)
            .putBoolean(KEY_SLEEP_ENABLED, settings.sleepEnabled)
            .putString(KEY_SLEEP_START, settings.sleepStart.toString())
            .putString(KEY_SLEEP_END, settings.sleepEnd.toString())
            .putBoolean(KEY_SHUFFLE, settings.shuffle)
            .putBoolean(KEY_SHOW_CLOCK, settings.showClock)
            .putBoolean(KEY_MUTED_VIDEO, settings.mutedVideo)
            .putString(KEY_FIT_MODE, settings.fitMode.name)
            .putFloat(KEY_DIM_OVERLAY, settings.dimOverlay)
            .putInt(KEY_VIDEO_MAX, settings.videoMaxSeconds)
            .apply()
    }

    private fun parseTime(value: String?, fallback: LocalTime): LocalTime {
        return runCatching { LocalTime.parse(value) }.getOrElse { fallback }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, fallback: T): T {
        return runCatching { enumValueOf<T>(value.orEmpty()) }.getOrElse { fallback }
    }

    private companion object {
        const val KEY_FOLDER_URI = "folder_uri"
        const val KEY_INTERVAL = "interval_seconds"
        const val KEY_TRANSITION = "transition_style"
        const val KEY_SLEEP_ENABLED = "sleep_enabled"
        const val KEY_SLEEP_START = "sleep_start"
        const val KEY_SLEEP_END = "sleep_end"
        const val KEY_SHUFFLE = "shuffle"
        const val KEY_SHOW_CLOCK = "show_clock"
        const val KEY_MUTED_VIDEO = "muted_video"
        const val KEY_FIT_MODE = "fit_mode"
        const val KEY_DIM_OVERLAY = "dim_overlay"
        const val KEY_VIDEO_MAX = "video_max_seconds"
    }
}
