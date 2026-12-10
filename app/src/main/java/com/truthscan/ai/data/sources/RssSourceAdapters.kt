package com.truthscan.ai.data.sources

import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceCategory
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.data.network.HttpClientProvider
import com.truthscan.ai.data.network.RssParser

class GoogleNewsRssAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "google_news_rss"
    override val name = "Google News RSS"
    override val category = SourceCategory.RSS_FEED
    override val regionTag = "India & Global"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val localeParams = when (region) {
            RegionScope.INDIA -> "hl=en-IN&gl=IN&ceid=IN:en"
            RegionScope.INTERNATIONAL -> "hl=en-US&gl=US&ceid=US:en"
            RegionScope.ALL -> "hl=en-IN&gl=IN&ceid=IN:en"
        }
        val url = "https://news.google.com/rss/search?q=${encodeParam(query)}&$localeParams"
        val res = http.getCached(url, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val articles = RssParser.parse(res.body, maxItems = 10)
        val items = articles.map { a ->
            val publisher = a.source.ifBlank { "Google News" }
            EvidenceItem(
                title = a.title,
                snippet = a.description.ifBlank { "Reported via $publisher." },
                url = a.link,
                sourceName = "$publisher (Google News RSS)",
                sourceCategory = category,
                publishedDate = a.pubDate.take(16),
                publisherRegion = if (region == RegionScope.INTERNATIONAL) "International" else "India/Global",
                relevanceScore = computeKeywordOverlap("${a.title} ${a.description}", keywords)
            )
        }

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, if (res.fromCache) "Cached" else "Live RSS"
            ),
            items
        )
    }
}

class BbcNewsRssAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "bbc_news_rss"
    override val name = "BBC News RSS"
    override val category = SourceCategory.RSS_FEED
    override val regionTag = "International & India"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val feedUrl = if (region == RegionScope.INDIA) {
            "https://feeds.bbci.co.uk/news/world/asia/india/rss.xml"
        } else {
            "https://feeds.bbci.co.uk/news/world/rss.xml"
        }
        val res = http.getCached(feedUrl, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val parsed = RssParser.parse(res.body, maxItems = 35)
        val matched = parsed.mapNotNull { a ->
            val score = computeKeywordOverlap("${a.title} ${a.description}", keywords)
            if (keywords.isNotEmpty() && score < 0.20) return@mapNotNull null
            EvidenceItem(
                title = a.title,
                snippet = a.description,
                url = a.link,
                sourceName = "BBC News",
                sourceCategory = category,
                publishedDate = a.pubDate.take(16),
                publisherRegion = if (region == RegionScope.INDIA) "India" else "International",
                relevanceScore = score
            )
        }.sortedByDescending { it.relevanceScore }.take(6)

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (matched.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                matched.size, elapsed, if (res.fromCache) "Cached RSS" else "Live RSS"
            ),
            matched
        )
    }
}

class ReutersPublicRssAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "reuters_public_feed"
    override val name = "Reuters (Permitted RSS Syndication)"
    override val category = SourceCategory.RSS_FEED
    override val regionTag = "International"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        // Reuters retired direct public XML feeds; query publicly permitted syndicated headlines via Google News RSS.
        val url = "https://news.google.com/rss/search?q=${encodeParam("site:reuters.com $query")}&hl=en-US&gl=US&ceid=US:en"
        val res = http.getCached(url, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val items = RssParser.parse(res.body, maxItems = 6).map { a ->
            EvidenceItem(
                title = a.title,
                snippet = a.description.ifBlank { "Syndicated Reuters wire headline." },
                url = a.link,
                sourceName = "Reuters",
                sourceCategory = category,
                publishedDate = a.pubDate.take(16),
                publisherRegion = "International",
                relevanceScore = computeKeywordOverlap("${a.title} ${a.description}", keywords)
            )
        }

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                items.size, elapsed, "Public Syndication"
            ),
            items
        )
    }
}

class TheHinduRssAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "the_hindu_rss"
    override val name = "The Hindu India RSS"
    override val category = SourceCategory.RSS_FEED
    override val regionTag = "India"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val res = http.getCached("https://www.thehindu.com/news/national/feeder/default.rss", cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val parsed = RssParser.parse(res.body, maxItems = 35)
        val matched = parsed.mapNotNull { a ->
            val score = computeKeywordOverlap("${a.title} ${a.description}", keywords)
            if (keywords.isNotEmpty() && score < 0.20) return@mapNotNull null
            EvidenceItem(
                title = a.title,
                snippet = a.description,
                url = a.link,
                sourceName = "The Hindu",
                sourceCategory = category,
                publishedDate = a.pubDate.take(16),
                publisherRegion = "India",
                relevanceScore = score
            )
        }.sortedByDescending { it.relevanceScore }.take(6)

        return SourceSearchResult(
            SourceExecutionStatus(
                id, name, category,
                if (matched.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                matched.size, elapsed, if (res.fromCache) "Cached RSS" else "Live RSS"
            ),
            matched
        )
    }
}
