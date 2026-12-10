package com.truthscan.ai.data.sources

import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.EvidenceStance
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceCategory
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.data.network.HttpClientProvider
import com.truthscan.ai.data.network.RssParser

class AltNewsAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "alt_news"
    override val name = "Alt News Fact-Check"
    override val category = SourceCategory.FACT_CHECK_FEED
    override val regionTag = "India"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val searchFeed = if (query.isNotBlank()) {
            "https://www.altnews.in/?s=${encodeParam(keywords.take(4).joinToString(" ").ifBlank { query })}&feed=rss2"
        } else {
            "https://www.altnews.in/feed/"
        }

        var res = http.getCached(searchFeed, cacheTtlMs)
        if (!res.isSuccess) {
            // Graceful fallback to public main feed
            res = http.getCached("https://www.altnews.in/feed/", cacheTtlMs)
        }
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val parsed = RssParser.parse(res.body, maxItems = 12)
        val items = parsed.mapNotNull { a ->
            val score = if (keywords.isEmpty()) 1.0 else computeKeywordOverlap("${a.title} ${a.description}", keywords)
            if (keywords.isNotEmpty() && score < 0.15) return@mapNotNull null
            EvidenceItem(
                title = a.title,
                snippet = a.description.ifBlank { "Fact-check investigation published by Alt News." },
                url = a.link,
                sourceName = "Alt News",
                sourceCategory = category,
                publishedDate = a.pubDate.take(16),
                factCheckRating = inferRatingFromHeadline(a.title),
                publisherRegion = "India",
                relevanceScore = score,
                stance = EvidenceStance.FACT_CHECK
            )
        }.take(6)

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, "Public Fact-Check Feed"
            ),
            items
        )
    }

    suspend fun fetchLatest(cacheTtlMs: Long): List<EvidenceItem> =
        search("", emptyList(), RegionScope.INDIA, cacheTtlMs).items
}

class BoomLiveAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "boom_live"
    override val name = "BOOM Live Fact-Check"
    override val category = SourceCategory.FACT_CHECK_FEED
    override val regionTag = "India"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val targetUrl = if (query.isBlank()) {
            "https://www.boomlive.in/feeds/fact-check"
        } else {
            "https://news.google.com/rss/search?q=${encodeParam("site:boomlive.in ${keywords.take(5).joinToString(" ").ifBlank { query }}")}&hl=en-IN&gl=IN&ceid=IN:en"
        }
        var res = http.getCached(targetUrl, cacheTtlMs)
        if (!res.isSuccess && query.isNotBlank()) {
            res = http.getCached("https://www.boomlive.in/feeds/fact-check", cacheTtlMs)
        }
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val parsed = RssParser.parse(res.body, maxItems = 12)
        val items = parsed.mapNotNull { a ->
            val score = if (keywords.isEmpty()) 1.0 else computeKeywordOverlap("${a.title} ${a.description}", keywords)
            if (keywords.isNotEmpty() && score < 0.15) return@mapNotNull null
            EvidenceItem(
                title = a.title,
                snippet = a.description.ifBlank { "Fact-check article from BOOM Live." },
                url = a.link,
                sourceName = "BOOM Live",
                sourceCategory = category,
                publishedDate = a.pubDate.take(16),
                factCheckRating = inferRatingFromHeadline(a.title),
                publisherRegion = "India",
                relevanceScore = score,
                stance = EvidenceStance.FACT_CHECK
            )
        }.take(6)

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, "Public Fact-Check Feed"
            ),
            items
        )
    }

    suspend fun fetchLatest(cacheTtlMs: Long): List<EvidenceItem> =
        search("", emptyList(), RegionScope.INDIA, cacheTtlMs).items
}

class FactlyIndiaAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "factly_india"
    override val name = "Factly India Fact-Check"
    override val category = SourceCategory.FACT_CHECK_FEED
    override val regionTag = "India"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val url = if (query.isBlank()) {
            "https://factly.in/feed/"
        } else {
            "https://factly.in/?s=${encodeParam(keywords.take(4).joinToString(" ").ifBlank { query })}&feed=rss2"
        }
        val res = http.getCached(url, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val parsed = RssParser.parse(res.body, maxItems = 10)
        val items = parsed.mapNotNull { a ->
            val score = if (keywords.isEmpty()) 1.0 else computeKeywordOverlap("${a.title} ${a.description}", keywords)
            if (keywords.isNotEmpty() && score < 0.15) return@mapNotNull null
            EvidenceItem(
                title = a.title,
                snippet = a.description.ifBlank { "IFCN-verified fact-check by Factly." },
                url = a.link,
                sourceName = "Factly",
                sourceCategory = category,
                publishedDate = a.pubDate.take(16),
                factCheckRating = inferRatingFromHeadline(a.title),
                publisherRegion = "India",
                relevanceScore = score,
                stance = EvidenceStance.FACT_CHECK
            )
        }.take(6)

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, "Public Fact-Check Feed"
            ),
            items
        )
    }

    suspend fun fetchLatest(cacheTtlMs: Long): List<EvidenceItem> =
        search("", emptyList(), RegionScope.INDIA, cacheTtlMs).items
}

internal fun inferRatingFromHeadline(title: String): String {
    val t = title.lowercase()
    return when {
        listOf("fake", "false", "hoax", "fabricated", "morphed", "digitally altered", "deepfake", "not true", "debunk").any { t.contains(it) } -> "False / Debunked"
        listOf("misleading", "out of context", "old video", "old photo", "unrelated", "cropped", "clipped").any { t.contains(it) } -> "Misleading / Out of Context"
        listOf("partly", "half", "exaggerated", "lacks context").any { t.contains(it) } -> "Partly False / Needs Context"
        listOf("true", "genuine", "real", "confirmed").any { t.contains(it) } -> "Verified / True"
        else -> "Fact-Check Review"
    }
}
