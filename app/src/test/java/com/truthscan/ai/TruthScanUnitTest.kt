package com.truthscan.ai

import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.EvidenceStance
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceCategory
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.SourceState
import com.truthscan.ai.data.model.Verdict
import com.truthscan.ai.data.network.RssParser
import com.truthscan.ai.data.network.UrlSecurityValidator
import com.truthscan.ai.domain.ClaimAnalyzer
import com.truthscan.ai.domain.VerificationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TruthScanUnitTest {

    @Test
    fun claimAnalyzer_extractsKeywordsAndYears() {
        val claim = ClaimAnalyzer.analyze("Viral claim says Reserve Bank of India banned 500 rupee notes in 2026.")
        assertFalse(claim.isUrl)
        assertTrue(claim.keywords.any { it.equals("Reserve", ignoreCase = true) || it.equals("India", ignoreCase = true) })
        assertTrue(claim.detectedYears.contains("2026"))
        assertTrue(claim.searchQuery.isNotBlank())
    }

    @Test
    fun urlValidator_blocksPrivateAndUnsafeSchemes() {
        assertFalse(UrlSecurityValidator.validate("javascript:alert(1)").isValid)
        assertFalse(UrlSecurityValidator.validate("http://127.0.0.1/admin").isValid)
        assertFalse(UrlSecurityValidator.validate("http://192.168.1.1/login").isValid)
        assertFalse(UrlSecurityValidator.validate("file:///etc/passwd").isValid)
    }

    @Test
    fun urlValidator_upgradesHttpAndFlagsShorteners() {
        val report = UrlSecurityValidator.validate("http://bit.ly/3fakeNews")
        assertTrue(report.isValid)
        assertTrue(report.normalizedUrl.startsWith("https://"))
        assertTrue(report.warnings.any { it.contains("Shortened", ignoreCase = true) })
        assertTrue(report.warnings.any { it.contains("HTTP", ignoreCase = true) })
    }

    @Test
    fun rssParser_parsesStandardRssItemsAndCleansHtml() {
        val sampleXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>Test Feed</title>
                <item>
                  <title><![CDATA[Fact Check: Old video shared as <b>recent flood</b>]]></title>
                  <link>https://www.altnews.in/sample-fact-check/</link>
                  <description>&lt;p&gt;This viral clip is from 2019 &amp;amp; unrelated.&lt;/p&gt;</description>
                  <pubDate>Thu, 10 Dec 2026 08:00:00 GMT</pubDate>
                  <source>Alt News</source>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val items = RssParser.parse(sampleXml)
        assertEquals(1, items.size)
        assertEquals("Fact Check: Old video shared as recent flood", items[0].title)
        assertEquals("https://www.altnews.in/sample-fact-check/", items[0].link)
        assertFalse(items[0].description.contains("<p>"))
    }

    @Test
    fun verdictParser_handlesAllSevenRequiredVerdicts() {
        assertEquals(Verdict.VERIFIED, Verdict.fromString("VERIFIED"))
        assertEquals(Verdict.MOSTLY_TRUE, Verdict.fromString("MOSTLY TRUE"))
        assertEquals(Verdict.MISLEADING, Verdict.fromString("MISLEADING"))
        assertEquals(Verdict.PARTLY_FALSE, Verdict.fromString("PARTLY_FALSE"))
        assertEquals(Verdict.FALSE, Verdict.fromString("FALSE"))
        assertEquals(Verdict.UNVERIFIED, Verdict.fromString("UNVERIFIED"))
        assertEquals(Verdict.DEVELOPING, Verdict.fromString("DEVELOPING"))
    }

    @Test
    fun evidenceSerialization_roundTripsCleanly() {
        val ev = EvidenceItem(
            title = "Sample Headline",
            snippet = "Sample Snippet",
            url = "https://www.bbc.com/news/world-12345",
            sourceName = "BBC News",
            sourceCategory = SourceCategory.RSS_FEED,
            publishedDate = "2026-12-10",
            stance = EvidenceStance.SUPPORTING
        )
        val restored = EvidenceItem.fromJson(ev.toJson())
        assertEquals(ev.title, restored.title)
        assertEquals(ev.url, restored.url)
        assertEquals(ev.stance, restored.stance)
        assertEquals(SourceState.RESPONDED, SourceExecutionStatus.fromJson(
            SourceExecutionStatus("bbc", "BBC", SourceCategory.RSS_FEED, SourceState.RESPONDED, 2, 120).toJson()
        ).state)
        assertEquals(RegionScope.INDIA, RegionScope.valueOf("INDIA"))
    }

    @Test
    fun localEngine_neverMarksMissingResultsAsFalse() {
        val analyzed = ClaimAnalyzer.analyze("Unusual niche local event happened yesterday in remote village")
        val statuses = listOf(
            SourceExecutionStatus("gdelt", "GDELT", SourceCategory.PUBLIC_API, SourceState.NO_MATCH, 0, 120)
        )
        val report = VerificationEngine.evaluateLocally(
            analyzed = analyzed,
            inputType = "CLAIM",
            headline = analyzed.centralClaim,
            sourceUrl = "",
            evidence = emptyList(),
            statuses = statuses,
            region = RegionScope.ALL
        )
        assertEquals(Verdict.UNVERIFIED, report.verdict)
        assertTrue(report.confidenceScore < 30)
    }

    @Test
    fun localEngine_marksFactCheckDebunkAsFalse() {
        val analyzed = ClaimAnalyzer.analyze("Viral claim says drinking bleach cures flu")
        val fc = EvidenceItem(
            title = "Fact Check: False claim about drinking bleach curing flu",
            snippet = "Medical authorities and fact-checkers confirm this is false and dangerous.",
            url = "https://www.altnews.in/bleach-debunk",
            sourceName = "Alt News",
            sourceCategory = SourceCategory.FACT_CHECK_FEED,
            factCheckRating = "False / Debunked",
            relevanceScore = 0.9,
            stance = EvidenceStance.FACT_CHECK
        )
        val report = VerificationEngine.evaluateLocally(
            analyzed = analyzed,
            inputType = "CLAIM",
            headline = analyzed.centralClaim,
            sourceUrl = "",
            evidence = listOf(fc),
            statuses = listOf(SourceExecutionStatus("alt_news", "Alt News", SourceCategory.FACT_CHECK_FEED, SourceState.RESPONDED, 1, 90)),
            region = RegionScope.INDIA
        )
        assertEquals(Verdict.FALSE, report.verdict)
        assertEquals(1, report.factCheckReferences.size)
        assertTrue(report.confidenceScore >= 70)
    }
}
