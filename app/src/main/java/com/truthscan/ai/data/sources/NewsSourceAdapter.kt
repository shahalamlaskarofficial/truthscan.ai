package com.truthscan.ai.data.sources

import com.truthscan.ai.data.local.AppPreferences
import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceCategory
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.data.network.HttpClientProvider
import java.net.URLEncoder

data class SourceSearchResult(
    val status: SourceExecutionStatus,
    val items: List<EvidenceItem>
)

interface NewsSourceAdapter {
    val id: String
    val name: String
    val category: SourceCategory
    val regionTag: String
    val requiresGatewayOrKey: Boolean get() = false

    suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult
}

internal fun encodeParam(value: String): String =
    URLEncoder.encode(value.trim(), "UTF-8")

internal fun computeKeywordOverlap(text: String, keywords: List<String>): Double {
    if (keywords.isEmpty() || text.isBlank()) return 0.0
    val lower = text.lowercase()
    val hits = keywords.count { kw -> kw.length >= 3 && lower.contains(kw.lowercase()) }
    return hits.toDouble() / keywords.size.toDouble()
}

internal fun buildAdapterList(
    http: HttpClientProvider,
    prefs: AppPreferences
): List<NewsSourceAdapter> = listOf(
    // Public APIs (No key required)
    GdeltDocAdapter(http),
    WikipediaRestAdapter(http),
    WikidataSparqlAdapter(http),

    // Keyed Free-Tier APIs (Routed securely via Cloudflare Worker)
    GoogleFactCheckAdapter(http, prefs),
    CurrentsApiAdapter(http, prefs),
    NewsDataAdapter(http, prefs),
    GuardianApiAdapter(http, prefs),

    // Public RSS Feeds
    GoogleNewsRssAdapter(http),
    BbcNewsRssAdapter(http),
    ReutersPublicRssAdapter(http),
    TheHinduRssAdapter(http),

    // Fact-Check Websites (Public Feeds)
    AltNewsAdapter(http),
    BoomLiveAdapter(http),
    FactlyIndiaAdapter(http)
)

internal fun mapHttpFailure(
    adapter: NewsSourceAdapter,
    code: Int,
    error: String?,
    latencyMs: Long
): SourceSearchResult {
    val state = when (code) {
        429 -> SourceState.RATE_LIMITED
        503 -> SourceState.UNCONFIGURED
        else -> SourceState.UNAVAILABLE
    }
    return SourceSearchResult(
        status = SourceExecutionStatus(
            sourceId = adapter.id,
            sourceName = adapter.name,
            category = adapter.category,
            state = state,
            itemCount = 0,
            latencyMs = latencyMs,
            detail = error ?: "HTTP $code"
        ),
        items = emptyList()
    )
}
