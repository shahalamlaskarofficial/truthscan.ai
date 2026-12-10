package com.truthscan.ai.domain

import com.truthscan.ai.data.local.AppPreferences
import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.EvidenceStance
import com.truthscan.ai.data.model.ExtractedClaim
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceCategory
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.data.model.Verdict
import com.truthscan.ai.data.model.VerificationReport
import com.truthscan.ai.data.network.HttpClientProvider
import com.truthscan.ai.data.sources.NewsSourceAdapter
import com.truthscan.ai.data.sources.buildAdapterList
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

class VerificationEngine(
    private val http: HttpClientProvider,
    private val prefs: AppPreferences
) {
    val adapters: List<NewsSourceAdapter> = buildAdapterList(http, prefs)

    suspend fun liveSearch(
        query: String,
        region: RegionScope
    ): Pair<List<EvidenceItem>, List<SourceExecutionStatus>> = coroutineScope {
        val analyzed = ClaimAnalyzer.analyze(query)
        val cacheMs = prefs.cacheTtlMinutes * 60_000L
        val enabled = adapters.filter { prefs.isSourceEnabled(it.id) }

        val results = enabled.map { adapter ->
            async {
                withTimeoutOrNull(9_500L) {
                    adapter.search(analyzed.searchQuery, analyzed.keywords, region, cacheMs)
                } ?: com.truthscan.ai.data.sources.SourceSearchResult(
                    SourceExecutionStatus(adapter.id, adapter.name, adapter.category, SourceState.UNAVAILABLE, 0, 9500L, "Timed out"),
                    emptyList()
                )
            }
        }.awaitAll()

        val allItems = results.flatMap { it.items }
            .distinctBy { it.url.ifBlank { it.title } }
            .sortedByDescending { it.relevanceScore }
        val statuses = results.map { it.status }
        allItems to statuses
    }

    suspend fun verifyClaim(
        rawInput: String,
        inputType: String,
        region: RegionScope,
        sourceUrl: String = "",
        headlineOverride: String = "",
        onSourceUpdate: (SourceExecutionStatus) -> Unit = {}
    ): VerificationReport = coroutineScope {
        val analyzed = ClaimAnalyzer.analyze(rawInput)
        val cacheMs = prefs.cacheTtlMinutes * 60_000L
        val enabled = adapters.filter { prefs.isSourceEnabled(it.id) }

        val sourceResults = enabled.map { adapter ->
            async {
                val r = withTimeoutOrNull(9_500L) {
                    adapter.search(analyzed.searchQuery, analyzed.keywords, region, cacheMs)
                } ?: com.truthscan.ai.data.sources.SourceSearchResult(
                    SourceExecutionStatus(adapter.id, adapter.name, adapter.category, SourceState.UNAVAILABLE, 0, 9500L, "Timed out"),
                    emptyList()
                )
                onSourceUpdate(r.status)
                r
            }
        }.awaitAll()

        val statuses = sourceResults.map { it.status }
        val deduped = sourceResults.flatMap { it.items }
            .distinctBy { it.url.ifBlank { it.title } }
            .sortedByDescending { it.relevanceScore }

        val headline = headlineOverride.ifBlank { analyzed.centralClaim.take(140) }

        // Classify evidence locally first as a grounded baseline
        val localReport = evaluateLocally(
            analyzed = analyzed,
            inputType = inputType,
            headline = headline,
            sourceUrl = sourceUrl,
            evidence = deduped,
            statuses = statuses,
            region = region
        )

        // Optionally enhance with Gemini (strictly grounded in retrieved evidence only)
        if (prefs.useAiAnalysis && deduped.isNotEmpty()) {
            val aiEnhanced = tryGeminiGroundedAnalysis(localReport, deduped)
            if (aiEnhanced != null) return@coroutineScope aiEnhanced
        }

        localReport
    }

    companion object {
        fun evaluateLocally(
        analyzed: ExtractedClaim,
        inputType: String,
        headline: String,
        sourceUrl: String,
        evidence: List<EvidenceItem>,
        statuses: List<SourceExecutionStatus>,
        region: RegionScope
    ): VerificationReport {
        val factChecks = mutableListOf<EvidenceItem>()
        val supporting = mutableListOf<EvidenceItem>()
        val contradicting = mutableListOf<EvidenceItem>()
        val related = mutableListOf<EvidenceItem>()

        val falseTerms = listOf("false", "fake", "hoax", "debunk", "fabricated", "morphed", "deepfake", "not true", "baseless", "pants on fire")
        val misleadingTerms = listOf("misleading", "out of context", "old video", "old photo", "unrelated", "altered", "partly", "missing context")

        for (item in evidence) {
            val combined = "${item.title} ${item.snippet} ${item.factCheckRating}".lowercase()
            val isFactCheck = item.sourceCategory == SourceCategory.FACT_CHECK_FEED ||
                item.stance == EvidenceStance.FACT_CHECK ||
                item.factCheckRating.isNotBlank()

            if (isFactCheck) {
                factChecks.add(item.copy(stance = EvidenceStance.FACT_CHECK))
                if (falseTerms.any { combined.contains(it) } || misleadingTerms.any { combined.contains(it) }) {
                    contradicting.add(item.copy(stance = EvidenceStance.CONTRADICTING))
                } else if (item.factCheckRating.contains("true", ignoreCase = true) || item.factCheckRating.contains("verified", ignoreCase = true)) {
                    supporting.add(item.copy(stance = EvidenceStance.SUPPORTING))
                }
            } else {
                val hasContradictionCue = falseTerms.any { combined.contains(it) } || combined.contains("denies") || combined.contains("refutes")
                when {
                    hasContradictionCue && item.relevanceScore >= 0.25 ->
                        contradicting.add(item.copy(stance = EvidenceStance.CONTRADICTING))
                    item.relevanceScore >= 0.35 ->
                        supporting.add(item.copy(stance = EvidenceStance.SUPPORTING))
                    else ->
                        related.add(item.copy(stance = EvidenceStance.RELATED))
                }
            }
        }

        val hasDebunkFalse = factChecks.any { fc ->
            falseTerms.any { "${fc.factCheckRating} ${fc.title}".lowercase().contains(it) }
        }
        val hasDebunkMisleading = factChecks.any { fc ->
            misleadingTerms.any { "${fc.factCheckRating} ${fc.title}".lowercase().contains(it) }
        }
        val independentSupportingDomains = supporting.map { it.sourceName }.distinct().size
        val respondingSources = statuses.count { it.state == SourceState.RESPONDED }

        // Detect outdated / recycled date context
        val evidenceYears = evidence.mapNotNull { Regex("\\b(20\\d{2})\\b").find(it.publishedDate)?.value }.distinct()
        val dateContextNote = if (analyzed.detectedYears.isNotEmpty() && evidenceYears.isNotEmpty() &&
            analyzed.detectedYears.none { it in evidenceYears }
        ) {
            "Date comparison flag: Claim references ${analyzed.detectedYears.joinToString(", ")}, whereas retrieved coverage is dated ${evidenceYears.joinToString(", ")}."
        } else ""

        // CRITICAL RULE: Missing search results NEVER prove a claim FALSE.
        val (verdict, confidence, explanation) = when {
            evidence.isEmpty() -> Triple(
                Verdict.UNVERIFIED,
                18,
                "No matching articles or fact-checks were found across the ${statuses.count { it.state != SourceState.UNCONFIGURED }} queried sources. Absence of retrieved coverage does not prove the claim false; treat as unverified until primary reporting appears."
            )
            hasDebunkFalse && supporting.isEmpty() -> Triple(
                Verdict.FALSE,
                minOf(94, 72 + factChecks.size * 7),
                "Independent fact-checking organizations have reviewed and rated this claim false, fabricated, or debunked. Inspect the fact-check references below for primary documentation."
            )
            hasDebunkFalse && supporting.isNotEmpty() -> Triple(
                Verdict.PARTLY_FALSE,
                minOf(86, 62 + factChecks.size * 6),
                "Fact-checkers flagged inaccurate or debunked assertions alongside partially corroborated reporting. Separate verified facts from the disputed portion."
            )
            hasDebunkMisleading -> Triple(
                Verdict.MISLEADING,
                minOf(88, 66 + factChecks.size * 6),
                "Retrieved fact-check reviews indicate this claim relies on out-of-context, recycled, or misleadingly framed material."
            )
            contradicting.size >= 2 && contradicting.size > supporting.size -> Triple(
                Verdict.FALSE,
                minOf(82, 55 + contradicting.size * 8),
                "Multiple independent sources contradict or refute key details in this claim."
            )
            independentSupportingDomains >= 3 && contradicting.isEmpty() -> Triple(
                Verdict.VERIFIED,
                minOf(92, 68 + independentSupportingDomains * 5),
                "Corroborated across $independentSupportingDomains independent news and reference sources retrieved during this scan."
            )
            independentSupportingDomains == 2 && contradicting.isEmpty() -> Triple(
                Verdict.MOSTLY_TRUE,
                minOf(82, 60 + respondingSources * 3),
                "Supported by multiple independent sources with no direct contradictions retrieved, though additional primary confirmation strengthens certainty."
            )
            independentSupportingDomains == 1 && contradicting.isEmpty() -> Triple(
                Verdict.DEVELOPING,
                46,
                "Limited to a single matching news source so far. This may be a developing or localized story awaiting broader independent confirmation."
            )
            supporting.isNotEmpty() && contradicting.isNotEmpty() -> Triple(
                Verdict.PARTLY_FALSE,
                58,
                "Retrieved sources show mixed evidence: ${supporting.size} supporting item(s) vs. ${contradicting.size} contradicting item(s). Review the side-by-side comparison."
            )
            else -> Triple(
                Verdict.UNVERIFIED,
                32,
                "Related articles were found, but none directly confirm or refute the exact central claim. TruthScan AI does not search the entire web—verify against official primary statements."
            )
        }

        val confidenceLabel = when {
            confidence >= 75 -> "High Confidence"
            confidence >= 45 -> "Moderate Confidence"
            else -> "Low Confidence"
        }

        return VerificationReport(
            inputType = inputType,
            rawInput = analyzed.originalInput,
            headline = headline,
            centralClaim = analyzed.centralClaim,
            sourceUrl = sourceUrl,
            verdict = verdict,
            confidenceScore = confidence,
            confidenceLabel = confidenceLabel,
            explanation = explanation,
            misleadingContext = dateContextNote,
            supportingEvidence = supporting.take(8),
            contradictingEvidence = contradicting.take(8),
            factCheckReferences = factChecks.take(8),
            relatedNews = related.take(8),
            sourceStatuses = statuses,
            analysisEngine = "Local Evidence Engine",
            regionScope = region
        )
    }

    }

    private suspend fun tryGeminiGroundedAnalysis(
        baseline: VerificationReport,
        evidence: List<EvidenceItem>
    ): VerificationReport? {
        val workerUrl = prefs.workerBaseUrl
        val userKey = prefs.optionalUserGeminiKey
        if (workerUrl.isBlank() && userKey.isBlank()) return null

        // Respect free-tier daily quota safety cap (45 local client requests/day default soft cap)
        if (prefs.getDailyGeminiCalls() >= 45) return null

        val allowedUrls = evidence.map { it.url }.toSet()
        val evidenceJson = JSONArray().apply {
            evidence.take(15).forEach { e ->
                put(JSONObject().apply {
                    put("title", e.title)
                    put("snippet", e.snippet.take(240))
                    put("source", e.sourceName)
                    put("date", e.publishedDate)
                    put("rating", e.factCheckRating)
                    put("url", e.url)
                })
            }
        }

        val responseJson: JSONObject? = if (workerUrl.isNotBlank()) {
            val payload = JSONObject().apply {
                put("claim", baseline.centralClaim)
                put("evidence", evidenceJson)
            }.toString()
            val res = http.postJson("$workerUrl/api/analyze", payload)
            if (!res.isSuccess) return null
            runCatching { JSONObject(res.body).optJSONObject("analysis") }.getOrNull()
        } else {
            val systemPrompt = "You are TruthScan AI. Base conclusions STRICTLY on EVIDENCE. Never invent URLs or facts. Missing evidence != FALSE (use UNVERIFIED or DEVELOPING). Return ONLY JSON: {\"verdict\":\"VERIFIED|MOSTLY_TRUE|MISLEADING|PARTLY_FALSE|FALSE|UNVERIFIED|DEVELOPING\",\"confidence\":0,\"explanation\":\"\",\"misleadingContext\":\"\",\"supportingUrls\":[],\"contradictingUrls\":[]}"
            val req = JSONObject().apply {
                put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(
                    JSONObject().put("text", JSONObject().put("claim", baseline.centralClaim).put("evidence", evidenceJson).toString())
                ))))
                put("generationConfig", JSONObject().put("temperature", 0.1).put("responseMimeType", "application/json"))
            }.toString()
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$userKey"
            val res = http.postJson(url, req)
            if (!res.isSuccess) return null
            runCatching {
                val text = JSONObject(res.body)
                    .optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
                    ?.optString("text").orEmpty()
                JSONObject(text)
            }.getOrNull()
        }

        if (responseJson == null) return null
        prefs.incrementDailyGeminiCalls()

        val aiVerdict = Verdict.fromString(responseJson.optString("verdict", baseline.verdict.name))
        val aiConfidence = responseJson.optInt("confidence", baseline.confidenceScore).coerceIn(5, 98)
        val aiExplanation = responseJson.optString("explanation").ifBlank { baseline.explanation }
        val aiMisleading = responseJson.optString("misleadingContext").ifBlank { baseline.misleadingContext }

        // Strict anti-hallucination filter: keep ONLY URLs actually present in retrieved evidence
        val aiSupportUrls = parseStringArray(responseJson.optJSONArray("supportingUrls")).filter { it in allowedUrls }.toSet()
        val aiContraUrls = parseStringArray(responseJson.optJSONArray("contradictingUrls")).filter { it in allowedUrls }.toSet()

        val byUrl = evidence.associateBy { it.url }
        val groundedSupport = aiSupportUrls.mapNotNull { byUrl[it]?.copy(stance = EvidenceStance.SUPPORTING) }
            .ifEmpty { baseline.supportingEvidence }
        val groundedContra = aiContraUrls.mapNotNull { byUrl[it]?.copy(stance = EvidenceStance.CONTRADICTING) }
            .ifEmpty { baseline.contradictingEvidence }

        val confLabel = when {
            aiConfidence >= 75 -> "High Confidence"
            aiConfidence >= 45 -> "Moderate Confidence"
            else -> "Low Confidence"
        }

        return baseline.copy(
            verdict = aiVerdict,
            confidenceScore = aiConfidence,
            confidenceLabel = confLabel,
            explanation = aiExplanation,
            misleadingContext = aiMisleading,
            supportingEvidence = groundedSupport,
            contradictingEvidence = groundedContra,
            analysisEngine = "Gemini Grounded AI"
        )
    }

    private fun parseStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }
}
