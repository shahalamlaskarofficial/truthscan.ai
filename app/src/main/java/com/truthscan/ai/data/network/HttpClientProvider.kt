package com.truthscan.ai.data.network

import com.truthscan.ai.data.local.TruthScanDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class HttpFetchResult(
    val code: Int,
    val body: String,
    val fromCache: Boolean = false,
    val error: String? = null
) {
    val isSuccess: Boolean get() = code in 200..299 && error == null
}

class HttpClientProvider(
    private val db: TruthScanDatabase? = null
) {
    private val lastHostCallMs = ConcurrentHashMap<String, Long>()
    private val minHostIntervalMs = 350L

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .writeTimeout(7, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun getCached(
        url: String,
        cacheTtlMs: Long = 15 * 60_000L,
        headers: Map<String, String> = emptyMap()
    ): HttpFetchResult = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://", ignoreCase = true)) {
            return@withContext HttpFetchResult(0, "", error = "Blocked non-HTTPS request")
        }

        if (cacheTtlMs > 0 && db != null) {
            val cached = db.getCachedResponse(url)
            if (cached != null) {
                return@withContext HttpFetchResult(200, cached, fromCache = true)
            }
        }

        throttleHost(url)

        runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "TruthScanAI/1.0 (Android Fact-Verification App; +https://github.com)")
                .header("Accept", "application/json, application/xml, text/xml, text/html, */*")
            headers.forEach { (k, v) -> reqBuilder.header(k, v) }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty().take(500_000)
                if (resp.isSuccessful && cacheTtlMs > 0 && db != null && rawBody.isNotBlank()) {
                    db.putCachedResponse(url, rawBody, cacheTtlMs)
                }
                HttpFetchResult(
                    code = resp.code,
                    body = rawBody,
                    error = if (resp.isSuccessful) null else "HTTP ${resp.code}"
                )
            }
        }.getOrElse { ex ->
            HttpFetchResult(0, "", error = ex.message ?: "Network error")
        }
    }

    suspend fun postJson(
        url: String,
        jsonBody: String,
        headers: Map<String, String> = emptyMap()
    ): HttpFetchResult = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://", ignoreCase = true)) {
            return@withContext HttpFetchResult(0, "", error = "Blocked non-HTTPS request")
        }
        throttleHost(url)
        runCatching {
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val reqBuilder = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody(mediaType))
                .header("User-Agent", "TruthScanAI/1.0 (Android)")
            headers.forEach { (k, v) -> reqBuilder.header(k, v) }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty().take(300_000)
                HttpFetchResult(
                    code = resp.code,
                    body = rawBody,
                    error = if (resp.isSuccessful) null else "HTTP ${resp.code}"
                )
            }
        }.getOrElse { ex ->
            HttpFetchResult(0, "", error = ex.message ?: "Network error")
        }
    }

    private suspend fun throttleHost(url: String) {
        val host = runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault("")
        if (host.isBlank()) return
        val now = System.currentTimeMillis()
        val prev = lastHostCallMs[host] ?: 0L
        val wait = minHostIntervalMs - (now - prev)
        if (wait > 0) delay(wait)
        lastHostCallMs[host] = System.currentTimeMillis()
    }
}
