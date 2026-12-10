package com.truthscan.ai.domain

import com.truthscan.ai.data.model.ExtractedClaim
import com.truthscan.ai.data.network.UrlSecurityValidator

object ClaimAnalyzer {

    private val stopWords = setOf(
        "the", "and", "for", "that", "with", "this", "from", "have", "has", "was", "were", "are",
        "been", "being", "will", "would", "could", "should", "about", "into", "over", "after",
        "before", "under", "between", "through", "during", "without", "within", "there", "their",
        "they", "them", "what", "when", "where", "which", "while", "who", "whom", "whose", "why",
        "how", "not", "but", "all", "any", "both", "each", "few", "more", "most", "other", "some",
        "such", "only", "own", "same", "than", "too", "very", "just", "now", "says", "said", "claim",
        "claims", "viral", "video", "photo", "image", "news", "breaking", "report", "reports",
        "people", "share", "shared", "forward", "forwarded", "whatsapp", "twitter", "facebook"
    )

    fun analyze(rawInput: String): ExtractedClaim {
        val cleaned = rawInput.trim().replace(Regex("\\s+"), " ")
        val isUrl = UrlSecurityValidator.looksLikeUrl(cleaned)
        val centralClaim = extractCentralClaim(cleaned)
        val keywords = extractKeywords(centralClaim)
        val searchQuery = keywords.take(7).joinToString(" ").ifBlank { centralClaim.take(90) }
        val years = Regex("\\b(19\\d{2}|20[0-3]\\d)\\b").findAll(cleaned).map { it.value }.distinct().toList()

        return ExtractedClaim(
            originalInput = cleaned,
            centralClaim = centralClaim,
            keywords = keywords,
            searchQuery = searchQuery,
            detectedYears = years,
            isUrl = isUrl
        )
    }

    private fun extractCentralClaim(text: String): String {
        if (text.length <= 220) return text
        val sentences = text.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.length >= 20 }
        if (sentences.isEmpty()) return text.take(220)
        // Prefer first substantive sentence containing numbers or proper nouns
        return sentences.maxByOrNull { s ->
            val hasNumbers = if (s.any { it.isDigit() }) 2 else 0
            val caps = s.split(" ").drop(1).count { it.firstOrNull()?.isUpperCase() == true }
            val lenBonus = if (s.length in 45..220) 3 else 0
            hasNumbers + caps + lenBonus
        }?.take(260) ?: sentences.first().take(260)
    }

    fun extractKeywords(text: String): List<String> {
        val tokens = text
            .replace(Regex("https?://\\S+"), " ")
            .replace(Regex("[^a-zA-Z0-9\\s'-]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim('\'', '-') }
            .filter { it.length >= 3 }

        val scored = linkedMapOf<String, Int>()
        tokens.forEachIndexed { idx, token ->
            val lower = token.lowercase()
            if (lower in stopWords) return@forEachIndexed
            val weight = when {
                token.all { it.isDigit() } -> 3
                idx > 0 && token.first().isUpperCase() -> 4 // Likely named entity
                token.length >= 7 -> 2
                else -> 1
            }
            scored[token] = (scored[token] ?: 0) + weight
        }

        return scored.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .distinctBy { it.lowercase() }
            .take(10)
    }
}
