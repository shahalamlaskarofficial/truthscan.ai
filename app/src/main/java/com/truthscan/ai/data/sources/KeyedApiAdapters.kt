package com.truthscan.ai.data.sources

import com.truthscan.ai.data.local.AppPreferences
import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.EvidenceStance
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceCategory
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.data.network.HttpClientProvider
import com.truthscan.ai.data.network.RssParser
import org.json.JSONObject

class GoogleFactCheckAdapter(
    private val http: HttpClientProvider,
    private val prefs: AppPreferences
) : NewsSourceAdapter {
    override val id = "google_fact_check"
    override val name = "Google Fact Check Tools API"
    override val category = SourceCategory.KEYED_API
    override val regionTag = "Global"
    override val requiresGatewayOrKey = true

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val base = prefs.workerBaseUrl
        if (base.isBlank()) {
            return SourceSearchResult(
                SourceExecutionStatus(id, name, category, SourceState.UNCONFIGURED, 0, 0, "Configure Cloudflare Worker URL in Settings"),
                emptyList()
            )
        }
        val start = System.currentTimeMillis()
        val url = "$base/api/factcheck?q=${encodeParam(query)}"
        val res = http.getCached(url, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val items = runCatching {
            val claims = JSONObject(res.body).optJSONArray("claims") ?: return@runCatching emptyList()
            val out = mutableListOf<EvidenceItem>()
            for (i in 0 until claims.length()) {
                val c = claims.optJSONObject(i) ?: continue
                val claimText = c.optString("text", "")
                val reviews = c.optJSONArray("claimReview") ?: continue
                val review = reviews.optJSONObject(0) ?: continue
                val reviewUrl = review.optString("url", "")
                val rating = review.optString("textualRating", "Reviewed")
                val publisher = review.optJSONObject("publisher")?.optString("name", "Fact-Checker").orEmpty()
                val title = review.optString("title", claimText).ifBlank { claimText }
                val date = review.optString("reviewDate", "").take(10)
                if (reviewUrl.isNotBlank()) {
                    out.add(
                        EvidenceItem(
                            title = title,
                            snippet = "Claim: $claimText | Rating by $publisher: $rating",
                            url = reviewUrl,
                            sourceName = "$publisher (Google Fact Check)",
                            sourceCategory = category,
                            publishedDate = date,
                            factCheckRating = rating,
                            publisherRegion = "Global",
                            relevanceScore = maxOf(0.65, computeKeywordOverlap("$title $claimText", keywords)),
                            stance = EvidenceStance.FACT_CHECK
                        )
                    )
                }
            }
            out
        }.getOrDefault(emptyList())

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, if (res.fromCache) "Cached" else "Via Gateway"
            ),
            items
        )
    }
}

class CurrentsApiAdapter(
    private val http: HttpClientProvider,
    private val prefs: AppPreferences
) : NewsSourceAdapter {
    override val id = "currents_api"
    override val name = "Currents API"
    override val category = SourceCategory.KEYED_API
    override val regionTag = "Global"
    override val requiresGatewayOrKey = true

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val base = prefs.workerBaseUrl
        if (base.isBlank()) {
            return SourceSearchResult(
                SourceExecutionStatus(id, name, category, SourceState.UNCONFIGURED, 0, 0, "Configure Cloudflare Worker URL in Settings"),
                emptyList()
            )
        }
        val start = System.currentTimeMillis()
        val url = "$base/api/currents?q=${encodeParam(query)}"
        val res = http.getCached(url, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val items = runCatching {
            val news = JSONObject(res.body).optJSONArray("news") ?: return@runCatching emptyList()
            (0 until minOf(news.length(), 8)).mapNotNull { i ->
                val n = news.optJSONObject(i) ?: return@mapNotNull null
                val title = n.optString("title").trim()
                val link = n.optString("url").trim()
                if (title.isBlank() || link.isBlank()) return@mapNotNull null
                val desc = n.optString("description").take(260)
                val pub = n.optString("published", "").take(10)
                EvidenceItem(
                    title = title,
                    snippet = desc,
                    url = link,
                    sourceName = name,
                    sourceCategory = category,
                    publishedDate = pub,
                    publisherRegion = "Global",
                    relevanceScore = computeKeywordOverlap("$title $desc", keywords)
                )
            }
        }.getOrDefault(emptyList())

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, if (res.fromCache) "Cached" else "Via Gateway"
            ),
            items
        )
    }
}

class NewsDataAdapter(
    private val http: HttpClientProvider,
    private val prefs: AppPreferences
) : NewsSourceAdapter {
    override val id = "newsdata_io"
    override val name = "NewsData.io API"
    override val category = SourceCategory.KEYED_API
    override val regionTag = "India & Global"
    override val requiresGatewayOrKey = true

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val base = prefs.workerBaseUrl
        if (base.isBlank()) {
            return SourceSearchResult(
                SourceExecutionStatus(id, name, category, SourceState.UNCONFIGURED, 0, 0, "Configure Cloudflare Worker URL in Settings"),
                emptyList()
            )
        }
        val start = System.currentTimeMillis()
        val country = if (region == RegionScope.INDIA) "&country=in" else ""
        val url = "$base/api/newsdata?q=${encodeParam(query)}$country"
        val res = http.getCached(url, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val items = runCatching {
            val arr = JSONObject(res.body).optJSONArray("results") ?: return@runCatching emptyList()
            (0 until minOf(arr.length(), 8)).mapNotNull { i ->
                val a = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = a.optString("title").trim()
                val link = a.optString("link").trim()
                if (title.isBlank() || link.isBlank()) return@mapNotNull null
                val desc = a.optString("description").take(260)
                val pub = a.optString("pubDate", "").take(10)
                val src = a.optString("source_id", "NewsData.io")
                EvidenceItem(
                    title = title,
                    snippet = desc,
                    url = link,
                    sourceName = "$src (NewsData.io)",
                    sourceCategory = category,
                    publishedDate = pub,
                    publisherRegion = if (region == RegionScope.INDIA) "India" else "Global",
                    relevanceScore = computeKeywordOverlap("$title $desc", keywords)
                )
            }
        }.getOrDefault(emptyList())

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, if (res.fromCache) "Cached" else "Via Gateway"
            ),
            items
        )
    }
}

class GuardianApiAdapter(
    private val http: HttpClientProvider,
    private val prefs: AppPreferences
) : NewsSourceAdapter {
    override val id = "guardian_open"
    override val name = "The Guardian Open Platform"
    override val category = SourceCategory.KEYED_API
    override val regionTag = "International"
    override val requiresGatewayOrKey = false

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val base = prefs.workerBaseUrl
        // Uses Worker secret if configured, otherwise documented public non-commercial "test" key
        val url = if (base.isNotBlank()) {
            "$base/api/guardian?q=${encodeParam(query)}"
        } else {
            "https://content.guardianapis.com/search?q=${encodeParam(query)}&page-size=6&show-fields=trailText,headline&api-key=test"
        }
        val res = http.getCached(url, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val items = runCatching {
            val arr = JSONObject(res.body).optJSONObject("response")?.optJSONArray("results")
                ?: return@runCatching emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val r = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = r.optString("webTitle").trim()
                val link = r.optString("webUrl").trim()
                if (title.isBlank() || link.isBlank()) return@mapNotNull null
                val trail = RssParser.cleanHtml(r.optJSONObject("fields")?.optString("trailText").orEmpty()).take(260)
                val date = r.optString("webPublicationDate", "").take(10)
                EvidenceItem(
                    title = title,
                    snippet = trail.ifBlank { "Published by The Guardian." },
                    url = link,
                    sourceName = "The Guardian",
                    sourceCategory = category,
                    publishedDate = date,
                    publisherRegion = "International",
                    relevanceScore = computeKeywordOverlap("$title $trail", keywords)
                )
            }
        }.getOrDefault(emptyList())

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, if (base.isNotBlank()) "Via Gateway" else "Public Test Tier"
            ),
            items
        )
    }
}
