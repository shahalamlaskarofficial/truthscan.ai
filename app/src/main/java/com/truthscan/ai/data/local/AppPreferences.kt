package com.truthscan.ai.data.local

import android.content.Context
import com.truthscan.ai.BuildConfig
import com.truthscan.ai.data.model.RegionScope
import java.time.LocalDate

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("truthscan_prefs", Context.MODE_PRIVATE)

    var isDarkMode: Boolean
        get() = prefs.getBoolean("dark_mode", true)
        set(value) = prefs.edit().putBoolean("dark_mode", value).apply()

    var defaultRegion: RegionScope
        get() = runCatching { RegionScope.valueOf(prefs.getString("region", RegionScope.ALL.name) ?: RegionScope.ALL.name) }
            .getOrDefault(RegionScope.ALL)
        set(value) = prefs.edit().putString("region", value.name).apply()

    var workerBaseUrl: String
        get() = (prefs.getString("worker_url", BuildConfig.WORKER_BASE_URL) ?: "").trim().trimEnd('/')
        set(value) = prefs.edit().putString("worker_url", value.trim().trimEnd('/')).apply()

    /**
     * Optional Bring-Your-Own-Key stored strictly in private device storage, NEVER committed to source code.
     */
    var optionalUserGeminiKey: String
        get() = (prefs.getString("user_gemini_key", "") ?: "").trim()
        set(value) = prefs.edit().putString("user_gemini_key", value.trim()).apply()

    var useAiAnalysis: Boolean
        get() = prefs.getBoolean("use_ai_analysis", true)
        set(value) = prefs.edit().putBoolean("use_ai_analysis", value).apply()

    var cacheTtlMinutes: Int
        get() = prefs.getInt("cache_ttl_min", 15).coerceIn(5, 120)
        set(value) = prefs.edit().putInt("cache_ttl_min", value.coerceIn(5, 120)).apply()

    fun isSourceEnabled(sourceId: String): Boolean =
        prefs.getBoolean("src_enabled_$sourceId", true)

    fun setSourceEnabled(sourceId: String, enabled: Boolean) {
        prefs.edit().putBoolean("src_enabled_$sourceId", enabled).apply()
    }

    fun getDailyGeminiCalls(): Int {
        val today = LocalDate.now().toString()
        val storedDate = prefs.getString("gemini_quota_date", "")
        if (storedDate != today) {
            prefs.edit().putString("gemini_quota_date", today).putInt("gemini_quota_count", 0).apply()
            return 0
        }
        return prefs.getInt("gemini_quota_count", 0)
    }

    fun incrementDailyGeminiCalls(): Int {
        val count = getDailyGeminiCalls() + 1
        prefs.edit().putInt("gemini_quota_count", count).apply()
        return count
    }
}
