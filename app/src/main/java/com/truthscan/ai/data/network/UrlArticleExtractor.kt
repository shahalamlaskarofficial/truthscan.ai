package com.truthscan.ai.data.network

data class ExtractedWebArticle(
    val url: String,
    val title: String,
    val description: String,
    val bodyPreview: String,
    val publishedDate: String,
    val siteName: String
)

class UrlArticleExtractor(private val http: HttpClientProvider) {

    suspend fun extract(validHttpsUrl: String): Result<ExtractedWebArticle> {
        val res = http.getCached(validHttpsUrl, cacheTtlMs = 10 * 60_000L)
        if (!res.isSuccess || res.body.isBlank()) {
            return Result.failure(IllegalStateException(res.error ?: "Unable to fetch page content"))
        }

        val html = res.body
        val title = extractMeta(html, "og:title")
            .ifBlank { extractMeta(html, "twitter:title") }
            .ifBlank { extractTagContent(html, "title") }
            .ifBlank { validHttpsUrl }

        val description = extractMeta(html, "og:description")
            .ifBlank { extractMeta(html, "description") }

        val siteName = extractMeta(html, "og:site_name")
            .ifBlank { runCatching { java.net.URI(validHttpsUrl).host.orEmpty().removePrefix("www.") }.getOrDefault("") }

        val pubDate = extractMeta(html, "article:published_time")
            .ifBlank { extractMeta(html, "pubdate") }

        val paragraphs = Regex("<p\\b[^>]*>(.*?)</p>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .findAll(html)
            .map { RssParser.cleanHtml(it.groupValues[1]) }
            .filter { it.length >= 45 }
            .take(8)
            .joinToString("\n\n")
            .take(1800)

        return Result.success(
            ExtractedWebArticle(
                url = validHttpsUrl,
                title = RssParser.cleanHtml(title),
                description = RssParser.cleanHtml(description),
                bodyPreview = paragraphs.ifBlank { RssParser.cleanHtml(description) },
                publishedDate = pubDate,
                siteName = RssParser.cleanHtml(siteName)
            )
        )
    }

    private fun extractMeta(html: String, key: String): String {
        val p1 = Regex(
            "<meta[^>]+(?:property|name)=[\"']${Regex.escape(key)}[\"'][^>]+content=[\"'](.*?)[\"']",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        p1.find(html)?.groupValues?.getOrNull(1)?.let { if (it.isNotBlank()) return it }

        val p2 = Regex(
            "<meta[^>]+content=[\"'](.*?)[\"'][^>]+(?:property|name)=[\"']${Regex.escape(key)}[\"']",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        return p2.find(html)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun extractTagContent(html: String, tag: String): String {
        val r = Regex("<$tag\\b[^>]*>(.*?)</$tag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        return r.find(html)?.groupValues?.getOrNull(1).orEmpty()
    }
}
