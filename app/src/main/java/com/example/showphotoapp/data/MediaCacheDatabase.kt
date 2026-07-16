package com.example.showphotoapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MediaCacheDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE media (
                uri TEXT PRIMARY KEY,
                display_name TEXT NOT NULL,
                mime_type TEXT,
                media_type TEXT NOT NULL,
                capture_epoch_millis INTEGER,
                date_source TEXT NOT NULL,
                last_modified_epoch_millis INTEGER,
                favorite INTEGER NOT NULL DEFAULT 0,
                hidden INTEGER NOT NULL DEFAULT 0,
                last_seen_scan INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX media_capture_idx ON media(capture_epoch_millis)")
        db.execSQL("CREATE INDEX media_hidden_idx ON media(hidden)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS media")
        onCreate(db)
    }

    fun getVisibleMedia(): List<MediaEntry> {
        val rows = mutableListOf<MediaEntry>()
        readableDatabase.query(
            "media",
            null,
            "hidden = 0",
            null,
            null,
            null,
            "favorite DESC, capture_epoch_millis DESC, display_name COLLATE NOCASE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows += cursor.toMediaEntry()
            }
        }
        return rows
    }

    fun getAllMedia(): List<MediaEntry> {
        val rows = mutableListOf<MediaEntry>()
        readableDatabase.query(
            "media",
            null,
            null,
            null,
            null,
            null,
            "display_name COLLATE NOCASE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows += cursor.toMediaEntry()
            }
        }
        return rows
    }

    fun upsertScanned(entries: List<MediaEntry>, scanId: Long) {
        writableDatabase.beginTransaction()
        try {
            for (entry in entries) {
                val values = ContentValues().apply {
                    put("uri", entry.uriString)
                    put("display_name", entry.displayName)
                    put("mime_type", entry.mimeType)
                    put("media_type", entry.mediaType.name)
                    putNullableLong("capture_epoch_millis", entry.captureEpochMillis)
                    put("date_source", entry.dateSource.name)
                    putNullableLong("last_modified_epoch_millis", entry.lastModifiedEpochMillis)
                    put("last_seen_scan", scanId)
                }
                writableDatabase.insertWithOnConflict(
                    "media",
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_IGNORE
                )
                writableDatabase.update(
                    "media",
                    values,
                    "uri = ?",
                    arrayOf(entry.uriString)
                )
            }
            writableDatabase.delete("media", "last_seen_scan <> ?", arrayOf(scanId.toString()))
            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
    }

    fun setFavorite(uriString: String, favorite: Boolean) {
        updateBoolean(uriString, "favorite", favorite)
    }

    fun setHidden(uriString: String, hidden: Boolean) {
        updateBoolean(uriString, "hidden", hidden)
    }

    private fun updateBoolean(uriString: String, column: String, value: Boolean) {
        val values = ContentValues().apply {
            put(column, if (value) 1 else 0)
        }
        writableDatabase.update("media", values, "uri = ?", arrayOf(uriString))
    }

    private fun ContentValues.putNullableLong(key: String, value: Long?) {
        if (value == null) {
            putNull(key)
        } else {
            put(key, value)
        }
    }

    private fun android.database.Cursor.toMediaEntry(): MediaEntry {
        return MediaEntry(
            uriString = getString(getColumnIndexOrThrow("uri")),
            displayName = getString(getColumnIndexOrThrow("display_name")),
            mimeType = getStringOrNull("mime_type"),
            mediaType = enumValueOrDefault(getString(getColumnIndexOrThrow("media_type")), MediaType.Photo),
            captureEpochMillis = getLongOrNull("capture_epoch_millis"),
            dateSource = enumValueOrDefault(getString(getColumnIndexOrThrow("date_source")), DateSource.Unknown),
            lastModifiedEpochMillis = getLongOrNull("last_modified_epoch_millis"),
            favorite = getInt(getColumnIndexOrThrow("favorite")) == 1,
            hidden = getInt(getColumnIndexOrThrow("hidden")) == 1
        )
    }

    private fun android.database.Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    private fun android.database.Cursor.getLongOrNull(column: String): Long? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getLong(index)
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, fallback: T): T {
        return runCatching { enumValueOf<T>(value) }.getOrElse { fallback }
    }

    private companion object {
        const val DB_NAME = "media_cache.db"
        const val DB_VERSION = 1
    }
}
