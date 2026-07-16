package com.example.showphotoapp.data

import java.time.LocalTime

enum class TransitionStyle {
    Random,
    Fade,
    Slide,
    Zoom,
    Dissolve
}

enum class FitMode {
    Fit,
    Fill
}

data class AppSettings(
    val folderUri: String? = null,
    val intervalSeconds: Int = 30,
    val transitionStyle: TransitionStyle = TransitionStyle.Random,
    val sleepEnabled: Boolean = true,
    val sleepStart: LocalTime = LocalTime.of(23, 0),
    val sleepEnd: LocalTime = LocalTime.of(7, 0),
    val shuffle: Boolean = true,
    val showClock: Boolean = true,
    val mutedVideo: Boolean = true,
    val fitMode: FitMode = FitMode.Fill,
    val dimOverlay: Float = 0f,
    val videoMaxSeconds: Int = 90
)
