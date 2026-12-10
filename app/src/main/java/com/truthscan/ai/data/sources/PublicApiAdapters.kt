package com.truthscan.ai.data.sources

import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceCategory
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.data.network.HttpClientProvider
import org.json.JSONObject

class GdeltDocAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "gdelt_doc"
    override val name = "GDELT DOC 2.0 API"
    override val category = SourceCategory.PUBLIC_API
    override val regionTag = "Global"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val scoped = when (region) {
            RegionScope.INDIA -> "$query sourcecountry:IN"
            else -> query
        }
        val url = "https://api.gdeltproject.org/api/v2/doc/doc?query=${encodeParam(scoped)}&mode=ArtList&maxrecords=8&sort=HybridRel&format=json"
        val res = http.getCached(url, cacheTtlMs)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val items = runCatching {
            val arr = JSONObject(res.body).optJSONArray("articles") ?: return@runCatching emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val a = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = a.optString("title").trim()
                val link = a.optString("url").trim()
                if (title.isBlank() || link.isBlank()) return@mapNotNull null
                val domain = a.optString("domain", "GDELT")
                val date = a.optString("seendate", "").take(10)
                val country = a.optString("sourcecountry", "Global")
                EvidenceItem(
                    title = title,
                    snippet = "Indexed global coverage via $domain ($country).",
                    url = link,
                    sourceName = "$domain (GDELT)",
                    sourceCategory = category,
                    publishedDate = date,
                    publisherRegion = country,
                    relevanceScore = computeKeywordOverlap(title, keywords)
                )
            }
        }.getOrDefault(emptyList())

        return SourceSearchResult(
            status = SourceExecutionStatus(
                sourceId = id,
                sourceName = name,
                category = category,
                state = if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                itemCount = items.size,
                latencyMs = elapsed,
                detail = if (res.fromCache) "Cached" else "Live"
            ),
            items = items
        )
    }
}

class WikipediaRestAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "wikipedia_rest"
    override val name = "Wikipedia REST API"
    override val category = SourceCategory.PUBLIC_API
    override val regionTag = "Reference"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val searchQuery = keywords.take(4).joinToString(" ").ifBlank { query }
        val searchUrl = "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${encodeParam(searchQuery)}&srlimit=3&format=json"
        val res = http.getCached(searchUrl, cacheTtlMs * 2)
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val items = mutableListOf<EvidenceItem>()
        runCatching {
            val hits = JSONObject(res.body).optJSONObject("query")?.optJSONArray("search") ?: return@runCatching
            for (i in 0 until minOf(hits.length(), 2)) {
                val h = hits.optJSONObject(i) ?: continue
                val pageTitle = h.optString("title").trim()
                if (pageTitle.isBlank()) continue
                val slug = encodeParam(pageTitle.replace(" ", "_"))
                val summaryRes = http.getCached("https://en.wikipedia.org/api/rest_v1/page/summary/$slug", cacheTtlMs * 2)
                if (summaryRes.isSuccess) {
                    val sObj = JSONObject(summaryRes.body)
                    val extract = sObj.optString("extract").take(320)
                    val pageUrl = sObj.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page")
                        .orEmpty().ifBlank { "https://en.wikipedia.org/wiki/$slug" }
                    val ts = sObj.optString("timestamp", "").take(10)
                    if (extract.isNotBlank()) {
                        items.add(
                            EvidenceItem(
                                title = "Wikipedia: $pageTitle",
                                snippet = extract,
                                url = pageUrl,
                                sourceName = name,
                                sourceCategory = category,
                                publishedDate = ts,
                                publisherRegion = "Reference",
                                relevanceScore = computeKeywordOverlap("$pageTitle $extract", keywords)
                            )
                        )
                    }
                }
            }
        }

        return SourceSearchResult(
            status = SourceExecutionStatus(
                sourceId = id,
                sourceName = name,
                category = category,
                state = if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                itemCount = items.size,
                latencyMs = elapsed,
                detail = if (res.fromCache) "Cached" else "Live"
            ),
            items = items
        )
    }
}

class WikidataSparqlAdapter(private val http: HttpClientProvider) : NewsSourceAdapter {
    override val id = "wikidata_sparql"
    override val name = "Wikidata SPARQL"
    override val category = SourceCategory.PUBLIC_API
    override val regionTag = "Reference"

    override suspend fun search(
        query: String,
        keywords: List<String>,
        region: RegionScope,
        cacheTtlMs: Long
    ): SourceSearchResult {
        val start = System.currentTimeMillis()
        val term = keywords.firstOrNull { it.length >= 4 }?.replace("\"", "")?.replace("\\", "")
            ?: query.split(" ").firstOrNull { it.length >= 4 }
            ?: return SourceSearchResult(
                SourceExecutionStatus(id, name, category, SourceState.NO_MATCH, 0, 0, "No entity term"),
                emptyList()
            )

        val sparql = """
            SELECT ?item ?itemLabel ?itemDescription WHERE {
              SERVICE wikibase:mwapi {
                bd:serviceParam wikibase:endpoint "www.wikidata.org";
                                wikibase:api "EntitySearch";
                                mwapi:search "$term";
                                mwapi:language "en".
                ?item wikibase:apiOutputItem mwapi:item.
              }
              SERVICE wikibase:label { bd:serviceParam wikibase:language "en". }
            } LIMIT 3
        """.trimIndent()

        val url = "https://query.wikidata.org/sparql?format=json&query=${encodeParam(sparql)}"
        val res = http.getCached(
            url = url,
            cacheTtlMs = cacheTtlMs * 2,
            headers = mapOf("Accept" to "application/sparql-results+json")
        )
        val elapsed = System.currentTimeMillis() - start
        if (!res.isSuccess) return mapHttpFailure(this, res.code, res.error, elapsed)

        val items = runCatching {
            val bindings = JSONObject(res.body).optJSONObject("results")?.optJSONArray("bindings")
                ?: return@runCatching emptyList()
            (0 until bindings.length()).mapNotNull { i ->
                val b = bindings.optJSONObject(i) ?: return@mapNotNull null
                val entityUrl = b.optJSONObject("item")?.optString("value").orEmpty()
                val label = b.optJSONObject("itemLabel")?.optString("value").orEmpty()
                val desc = b.optJSONObject("itemDescription")?.optString("value").orEmpty()
                if (label.isBlank() || entityUrl.isBlank()) return@mapNotNull null
                EvidenceItem(
                    title = "Wikidata Entity: $label",
                    snippet = desc.ifBlank { "Structured knowledge graph entry on Wikidata." },
                    url = entityUrl.replace("http://", "https://"),
                    sourceName = name,
                    sourceCategory = category,
                    publisherRegion = "Reference",
                    relevanceScore = computeKeywordOverlap("$label $desc", keywords)
                )
            }
        }.getOrDefault(emptyList())

        return SourceSearchResult(
            status = SourceExecutionStatus(
                sourceId = id,
                sourceName = name,
                category = category,
                state = if (items.isNotEmpty()) SourceState.RESPONDED else SourceState.NO_MATCH,
                itemCount = items.size,
                latencyMs = elapsed,
                detail = if (res.fromCache) "Cached" else "Live"
            ),
            items = items
        )
    }
}
