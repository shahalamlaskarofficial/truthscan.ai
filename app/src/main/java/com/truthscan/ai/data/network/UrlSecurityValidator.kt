package com.truthscan.ai.data.network

import com.truthscan.ai.data.model.UrlSecurityReport
import java.net.URI
import java.util.Locale

object UrlSecurityValidator {

    private val shortenerDomains = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly", "rb.gy", "cutt.ly"
    )

    private val highRiskTlds = setOf(
        ".xyz", ".top", ".click", ".gq", ".tk", ".ml", ".cf", ".zip", ".mov"
    )

    private val privateHostPatterns = listOf(
        Regex("^localhost$", RegexOption.IGNORE_CASE),
        Regex("^127\\..*"),
        Regex("^10\\..*"),
        Regex("^192\\.168\\..*"),
        Regex("^172\\.(1[6-9]|2[0-9]|3[0-1])\\..*"),
        Regex("^169\\.254\\..*"),
        Regex("^0\\.0\\.0\\.0$"),
        Regex("^::1$")
    )

    fun looksLikeUrl(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.contains("\n") || trimmed.contains(" ")) return false
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            Regex("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(/.*)?$").matches(trimmed)
    }

    fun validate(rawInput: String): UrlSecurityReport {
        val cleaned = rawInput.trim()
        if (cleaned.isBlank()) {
            return UrlSecurityReport("", false, false, "", emptyList(), "URL is empty.")
        }
        val lower = cleaned.lowercase(Locale.US)
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:") || lower.startsWith("ftp:")) {
            return UrlSecurityReport(cleaned, false, false, "", emptyList(), "Blocked unsafe URI scheme.")
        }

        val normalized = if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            "https://$cleaned"
        } else {
            cleaned
        }

        val uri = runCatching { URI(normalized) }.getOrNull()
            ?: return UrlSecurityReport(normalized, false, false, "", emptyList(), "Malformed URL syntax.")

        val scheme = uri.scheme?.lowercase(Locale.US) ?: ""
        if (scheme != "https" && scheme != "http") {
            return UrlSecurityReport(normalized, false, false, "", emptyList(), "Only HTTP/HTTPS web links are permitted.")
        }

        val host = uri.host?.lowercase(Locale.US)
            ?: return UrlSecurityReport(normalized, false, false, "", emptyList(), "URL is missing a valid hostname.")

        if (privateHostPatterns.any { it.matches(host) } || host.endsWith(".local") || host.endsWith(".internal")) {
            return UrlSecurityReport(normalized, false, scheme == "https", host, emptyList(), "Blocked private/local network address for security.")
        }

        val warnings = mutableListOf<String>()
        val isHttps = scheme == "https"
        if (!isHttps) {
            warnings.add("Uses unencrypted HTTP. TruthScan will upgrade to HTTPS before fetching.")
        }
        if (host.startsWith("xn--") || host.contains(".xn--")) {
            warnings.add("Internationalized Punycode domain detected (potential homograph spoofing).")
        }
        if (shortenerDomains.any { host == it || host.endsWith(".$it") }) {
            warnings.add("Shortened redirect link obscures the real news publisher.")
        }
        if (highRiskTlds.any { host.endsWith(it) }) {
            warnings.add("Domain uses a TLD frequently associated with low-credibility or spoofed sites.")
        }
        if (uri.userInfo != null) {
            warnings.add("Contains embedded credentials (@ symbol) often used in phishing links.")
        }

        val safeUrl = if (!isHttps) normalized.replaceFirst("http://", "https://", ignoreCase = true) else normalized
        return UrlSecurityReport(
            normalizedUrl = safeUrl,
            isValid = true,
            isHttps = isHttps,
            host = host,
            warnings = warnings
        )
    }
}
