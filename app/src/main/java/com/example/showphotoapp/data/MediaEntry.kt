package com.example.showphotoapp.data

enum class MediaType {
    Photo,
    Video
}

enum class DateSource {
    Exif,
    VideoMetadata,
    ModifiedTime,
    Unknown
}

data class MediaEntry(
    val uriString: String,
    val displayName: String,
    val mimeType: String?,
    val mediaType: MediaType,
    val captureEpochMillis: Long?,
    val dateSource: DateSource,
    val lastModifiedEpochMillis: Long?,
    val favorite: Boolean = false,
    val hidden: Boolean = false
)
