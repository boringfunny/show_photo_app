package com.example.showphotoapp.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.exifinterface.media.ExifInterface
import com.example.showphotoapp.domain.DateParsers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaScanner(private val context: Context) {
    suspend fun scan(folderUri: Uri, database: MediaCacheDatabase): ScanResult {
        return withContext(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(context, folderUri)
                ?: return@withContext ScanResult(0, listOf("无法打开已授权目录"))
            val warnings = mutableListOf<String>()
            val entries = mutableListOf<MediaEntry>()
            collect(root, entries, warnings)
            database.upsertScanned(entries, System.currentTimeMillis())
            ScanResult(entries.size, warnings)
        }
    }

    private fun collect(
        document: DocumentFile,
        entries: MutableList<MediaEntry>,
        warnings: MutableList<String>
    ) {
        if (document.isDirectory) {
            document.listFiles().forEach { child -> collect(child, entries, warnings) }
            return
        }

        if (!document.isFile) {
            return
        }

        val mediaType = classify(document) ?: return
        val uri = document.uri
        val lastModified = document.lastModified().takeIf { it > 0 }
        val dateInfo = when (mediaType) {
            MediaType.Photo -> readPhotoDate(uri, lastModified)
            MediaType.Video -> readVideoDate(uri, lastModified)
        }

        if (dateInfo.warning != null) {
            warnings += "${document.name ?: uri.lastPathSegment.orEmpty()}: ${dateInfo.warning}"
        }

        entries += MediaEntry(
            uriString = uri.toString(),
            displayName = document.name ?: uri.lastPathSegment ?: "media",
            mimeType = document.type,
            mediaType = mediaType,
            captureEpochMillis = dateInfo.epochMillis,
            dateSource = dateInfo.source,
            lastModifiedEpochMillis = lastModified
        )
    }

    private fun classify(document: DocumentFile): MediaType? {
        val name = document.name.orEmpty().lowercase()
        val mime = document.type.orEmpty().lowercase()
        return when {
            mime.startsWith("image/") || imageExtensions.any { name.endsWith(it) } -> MediaType.Photo
            mime.startsWith("video/") || videoExtensions.any { name.endsWith(it) } -> MediaType.Video
            else -> null
        }
    }

    private fun readPhotoDate(uri: Uri, lastModified: Long?): DateInfo {
        val exifMillis = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                DateParsers.parseExifDateTime(
                    exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                        ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                )
            }
        }.getOrNull()

        return when {
            exifMillis != null -> DateInfo(exifMillis, DateSource.Exif, null)
            lastModified != null -> DateInfo(lastModified, DateSource.ModifiedTime, "未读取到 EXIF 拍摄时间，使用文件修改时间")
            else -> DateInfo(null, DateSource.Unknown, "未读取到拍摄时间或文件修改时间")
        }
    }

    private fun readVideoDate(uri: Uri, lastModified: Long?): DateInfo {
        val metadataMillis = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                DateParsers.parseVideoDateTime(
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
                )
            } finally {
                retriever.release()
            }
        }.getOrNull()

        return when {
            metadataMillis != null -> DateInfo(metadataMillis, DateSource.VideoMetadata, null)
            lastModified != null -> DateInfo(lastModified, DateSource.ModifiedTime, "未读取到视频拍摄时间，使用文件修改时间")
            else -> DateInfo(null, DateSource.Unknown, "未读取到视频拍摄时间或文件修改时间")
        }
    }

    data class ScanResult(
        val mediaCount: Int,
        val warnings: List<String>
    )

    private data class DateInfo(
        val epochMillis: Long?,
        val source: DateSource,
        val warning: String?
    )

    private companion object {
        val imageExtensions = listOf(".jpg", ".jpeg", ".png", ".webp", ".heic")
        val videoExtensions = listOf(".mp4", ".3gp", ".mov")
    }
}
