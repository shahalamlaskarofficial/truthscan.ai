package com.truthscan.ai.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class Verdict(val label: String, val shortDesc: String) {
    VERIFIED("VERIFIED", "Multiple independent sources corroborate this claim."),
    MOSTLY_TRUE("MOSTLY TRUE", "Core claim is supported with minor caveats or missing context."),
    MISLEADING("MISLEADING", "Real elements are framed deceptively, out of context, or outdated."),
    PARTLY_FALSE("PARTLY FALSE", "Mixes accurate details with demonstrably inaccurate claims."),
    FALSE("FALSE", "Directly contradicted by credible fact-checks or primary evidence."),
    UNVERIFIED("UNVERIFIED", "Insufficient retrieved evidence to confirm or refute this claim."),
    DEVELOPING("DEVELOPING", "Breaking or rapidly evolving story with incomplete confirmation.");

    companion object {
        fun fromString(raw: String): Verdict =
            entries.firstOrNull { it.name.equals(raw.trim().replace(" ", "_"), ignoreCase = true) }
                ?: UNVERIFIED
    }
}

enum class SourceCategory(val displayName: String) {
    PUBLIC_API("Public API"),
    KEYED_API("API (Free Key)"),
    RSS_FEED("Public RSS Feed"),
    FACT_CHECK_FEED("Fact-Check Website")
}

enum class RegionScope(val label: String) {
    ALL("All Regions"),
    INDIA("India"),
    INTERNATIONAL("International")
}

enum class EvidenceStance {
    SUPPORTING,
    CONTRADICTING,
    FACT_CHECK,
    RELATED
}

enum class SourceState {
    RESPONDED,
    NO_MATCH,
    UNCONFIGURED,
    RATE_LIMITED,
    UNAVAILABLE
}

data class EvidenceItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val snippet: String,
    val url: String,
    val sourceName: String,
    val sourceCategory: SourceCategory,
    val publishedDate: String = "",
    val factCheckRating: String = "",
    val publisherRegion: String = "Global",
    val relevanceScore: Double = 0.0,
    val stance: EvidenceStance = EvidenceStance.RELATED
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("snippet", snippet)
        put("url", url)
        put("sourceName", sourceName)
        put("sourceCategory", sourceCategory.name)
        put("publishedDate", publishedDate)
        put("factCheckRating", factCheckRating)
        put("publisherRegion", publisherRegion)
        put("relevanceScore", relevanceScore)
        put("stance", stance.name)
    }

    companion object {
        fun fromJson(obj: JSONObject): EvidenceItem = EvidenceItem(
            id = obj.optString("id", UUID.randomUUID().toString()),
            title = obj.optString("title", ""),
            snippet = obj.optString("snippet", ""),
            url = obj.optString("url", ""),
            sourceName = obj.optString("sourceName", ""),
            sourceCategory = runCatching { SourceCategory.valueOf(obj.optString("sourceCategory")) }
                .getOrDefault(SourceCategory.RSS_FEED),
            publishedDate = obj.optString("publishedDate", ""),
            factCheckRating = obj.optString("factCheckRating", ""),
            publisherRegion = obj.optString("publisherRegion", "Global"),
            relevanceScore = obj.optDouble("relevanceScore", 0.0),
            stance = runCatching { EvidenceStance.valueOf(obj.optString("stance")) }
                .getOrDefault(EvidenceStance.RELATED)
        )
    }
}

data class SourceExecutionStatus(
    val sourceId: String,
    val sourceName: String,
    val category: SourceCategory,
    val state: SourceState,
    val itemCount: Int = 0,
    val latencyMs: Long = 0L,
    val detail: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("sourceId", sourceId)
        put("sourceName", sourceName)
        put("category", category.name)
        put("state", state.name)
        put("itemCount", itemCount)
        put("latencyMs", latencyMs)
        put("detail", detail)
    }

    companion object {
        fun fromJson(obj: JSONObject): SourceExecutionStatus = SourceExecutionStatus(
            sourceId = obj.optString("sourceId", ""),
            sourceName = obj.optString("sourceName", ""),
            category = runCatching { SourceCategory.valueOf(obj.optString("category")) }
                .getOrDefault(SourceCategory.RSS_FEED),
            state = runCatching { SourceState.valueOf(obj.optString("state")) }
                .getOrDefault(SourceState.UNAVAILABLE),
            itemCount = obj.optInt("itemCount", 0),
            latencyMs = obj.optLong("latencyMs", 0L),
            detail = obj.optString("detail", "")
        )
    }
}

data class ExtractedClaim(
    val originalInput: String,
    val centralClaim: String,
    val keywords: List<String>,
    val searchQuery: String,
    val detectedYears: List<String>,
    val isUrl: Boolean
)

data class UrlSecurityReport(
    val normalizedUrl: String,
    val isValid: Boolean,
    val isHttps: Boolean,
    val host: String,
    val warnings: List<String>,
    val blockedReason: String? = null
)

data class VerificationReport(
    val id: String = UUID.randomUUID().toString(),
    val inputType: String,
    val rawInput: String,
    val headline: String,
    val centralClaim: String,
    val sourceUrl: String = "",
    val verdict: Verdict,
    val confidenceScore: Int,
    val confidenceLabel: String,
    val explanation: String,
    val misleadingContext: String = "",
    val supportingEvidence: List<EvidenceItem>,
    val contradictingEvidence: List<EvidenceItem>,
    val factCheckReferences: List<EvidenceItem>,
    val relatedNews: List<EvidenceItem>,
    val sourceStatuses: List<SourceExecutionStatus>,
    val analysisEngine: String,
    val regionScope: RegionScope = RegionScope.ALL,
    val timestampMs: Long = System.currentTimeMillis(),
    val isBookmarked: Boolean = false
) {
    val sourcesChecked: List<SourceExecutionStatus>
        get() = sourceStatuses.filter { it.state == SourceState.RESPONDED || it.state == SourceState.NO_MATCH }

    val sourcesUnavailable: List<SourceExecutionStatus>
        get() = sourceStatuses.filter {
            it.state == SourceState.UNAVAILABLE || it.state == SourceState.RATE_LIMITED || it.state == SourceState.UNCONFIGURED
        }

    val allEvidence: List<EvidenceItem>
        get() = (factCheckReferences + supportingEvidence + contradictingEvidence + relatedNews)
            .distinctBy { it.url.ifBlank { it.title } }

    fun toJsonString(): String = JSONObject().apply {
        put("id", id)
        put("inputType", inputType)
        put("rawInput", rawInput)
        put("headline", headline)
        put("centralClaim", centralClaim)
        put("sourceUrl", sourceUrl)
        put("verdict", verdict.name)
        put("confidenceScore", confidenceScore)
        put("confidenceLabel", confidenceLabel)
        put("explanation", explanation)
        put("misleadingContext", misleadingContext)
        put("supportingEvidence", JSONArray().apply { supportingEvidence.forEach { put(it.toJson()) } })
        put("contradictingEvidence", JSONArray().apply { contradictingEvidence.forEach { put(it.toJson()) } })
        put("factCheckReferences", JSONArray().apply { factCheckReferences.forEach { put(it.toJson()) } })
        put("relatedNews", JSONArray().apply { relatedNews.forEach { put(it.toJson()) } })
        put("sourceStatuses", JSONArray().apply { sourceStatuses.forEach { put(it.toJson()) } })
        put("analysisEngine", analysisEngine)
        put("regionScope", regionScope.name)
        put("timestampMs", timestampMs)
        put("isBookmarked", isBookmarked)
    }.toString()

    companion object {
        private fun parseEvidenceArray(arr: JSONArray?): List<EvidenceItem> {
            if (arr == null) return emptyList()
            return (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let { EvidenceItem.fromJson(it) }
            }
        }

        private fun parseStatusArray(arr: JSONArray?): List<SourceExecutionStatus> {
            if (arr == null) return emptyList()
            return (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let { SourceExecutionStatus.fromJson(it) }
            }
        }

        fun fromJsonString(raw: String, bookmarkedOverride: Boolean? = null): VerificationReport {
            val obj = JSONObject(raw)
            return VerificationReport(
                id = obj.optString("id", UUID.randomUUID().toString()),
                inputType = obj.optString("inputType", "CLAIM"),
                rawInput = obj.optString("rawInput", ""),
                headline = obj.optString("headline", ""),
                centralClaim = obj.optString("centralClaim", ""),
                sourceUrl = obj.optString("sourceUrl", ""),
                verdict = Verdict.fromString(obj.optString("verdict", "UNVERIFIED")),
                confidenceScore = obj.optInt("confidenceScore", 0),
                confidenceLabel = obj.optString("confidenceLabel", "Low"),
                explanation = obj.optString("explanation", ""),
                misleadingContext = obj.optString("misleadingContext", ""),
                supportingEvidence = parseEvidenceArray(obj.optJSONArray("supportingEvidence")),
                contradictingEvidence = parseEvidenceArray(obj.optJSONArray("contradictingEvidence")),
                factCheckReferences = parseEvidenceArray(obj.optJSONArray("factCheckReferences")),
                relatedNews = parseEvidenceArray(obj.optJSONArray("relatedNews")),
                sourceStatuses = parseStatusArray(obj.optJSONArray("sourceStatuses")),
                analysisEngine = obj.optString("analysisEngine", "Local Evidence Engine"),
                regionScope = runCatching { RegionScope.valueOf(obj.optString("regionScope")) }
                    .getOrDefault(RegionScope.ALL),
                timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                isBookmarked = bookmarkedOverride ?: obj.optBoolean("isBookmarked", false)
            )
        }
    }
}
