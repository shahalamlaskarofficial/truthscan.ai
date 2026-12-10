package com.truthscan.ai.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.truthscan.ai.data.model.VerificationReport

class TruthScanDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE reports (
                id TEXT PRIMARY KEY,
                headline TEXT NOT NULL,
                verdict TEXT NOT NULL,
                timestamp_ms INTEGER NOT NULL,
                is_bookmarked INTEGER NOT NULL DEFAULT 0,
                payload_json TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_reports_ts ON reports(timestamp_ms DESC)")

        db.execSQL(
            """
            CREATE TABLE api_cache (
                cache_key TEXT PRIMARY KEY,
                response_body TEXT NOT NULL,
                expires_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS reports")
        db.execSQL("DROP TABLE IF EXISTS api_cache")
        onCreate(db)
    }

    fun saveReport(report: VerificationReport) {
        val values = ContentValues().apply {
            put("id", report.id)
            put("headline", report.headline)
            put("verdict", report.verdict.name)
            put("timestamp_ms", report.timestampMs)
            put("is_bookmarked", if (report.isBookmarked) 1 else 0)
            put("payload_json", report.toJsonString())
        }
        writableDatabase.insertWithOnConflict("reports", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllReports(): List<VerificationReport> {
        val list = mutableListOf<VerificationReport>()
        readableDatabase.rawQuery(
            "SELECT payload_json, is_bookmarked FROM reports ORDER BY timestamp_ms DESC LIMIT 150",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val json = cursor.getString(0)
                val bookmarked = cursor.getInt(1) == 1
                runCatching { VerificationReport.fromJsonString(json, bookmarked) }
                    .onSuccess { list.add(it) }
            }
        }
        return list
    }

    fun getBookmarkedReports(): List<VerificationReport> {
        val list = mutableListOf<VerificationReport>()
        readableDatabase.rawQuery(
            "SELECT payload_json FROM reports WHERE is_bookmarked = 1 ORDER BY timestamp_ms DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { VerificationReport.fromJsonString(cursor.getString(0), true) }
                    .onSuccess { list.add(it) }
            }
        }
        return list
    }

    fun setBookmarked(reportId: String, bookmarked: Boolean) {
        val values = ContentValues().apply {
            put("is_bookmarked", if (bookmarked) 1 else 0)
        }
        writableDatabase.update("reports", values, "id = ?", arrayOf(reportId))
    }

    fun deleteReport(reportId: String) {
        writableDatabase.delete("reports", "id = ?", arrayOf(reportId))
    }

    fun clearHistory(keepBookmarks: Boolean = true) {
        if (keepBookmarks) {
            writableDatabase.delete("reports", "is_bookmarked = 0", null)
        } else {
            writableDatabase.delete("reports", null, null)
        }
    }

    fun getCachedResponse(key: String): String? {
        val now = System.currentTimeMillis()
        readableDatabase.rawQuery(
            "SELECT response_body, expires_at FROM api_cache WHERE cache_key = ?",
            arrayOf(key)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val body = cursor.getString(0)
                val expires = cursor.getLong(1)
                if (expires > now) return body
            }
        }
        return null
    }

    fun putCachedResponse(key: String, body: String, ttlMs: Long) {
        val values = ContentValues().apply {
            put("cache_key", key)
            put("response_body", body)
            put("expires_at", System.currentTimeMillis() + ttlMs)
        }
        writableDatabase.insertWithOnConflict("api_cache", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun purgeExpiredCache() {
        writableDatabase.delete("api_cache", "expires_at < ?", arrayOf(System.currentTimeMillis().toString()))
    }

    fun clearApiCache(): Int = writableDatabase.delete("api_cache", null, null)

    fun getCacheEntryCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM api_cache", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    companion object {
        private const val DB_NAME = "truthscan_ai.db"
        private const val DB_VERSION = 1
    }
}
