package com.truthscan.ai.data.network

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

data class RssArticle(
    val title: String,
    val link: String,
    val description: String,
    val pubDate: String,
    val source: String = ""
)

object RssParser {

    fun parse(xml: String, maxItems: Int = 15): List<RssArticle> {
        if (xml.isBlank()) return emptyList()
        val domParsed = runCatching { parseWithDom(xml, maxItems) }.getOrDefault(emptyList())
        if (domParsed.isNotEmpty()) return domParsed
        return parseWithRegexFallback(xml, maxItems)
    }

    private fun parseWithDom(xml: String, maxItems: Int): List<RssArticle> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        val results = mutableListOf<RssArticle>()

        val items = doc.getElementsByTagName("item")
        for (i in 0 until minOf(items.length, maxItems)) {
            val el = items.item(i) as? Element ?: continue
            val title = cleanHtml(childText(el, "title"))
            val link = childText(el, "link").trim()
            val desc = cleanHtml(childText(el, "description")).take(320)
            val pubDate = childText(el, "pubDate").trim()
            val source = cleanHtml(childText(el, "source"))
            if (title.isNotBlank() && link.isNotBlank()) {
                results.add(RssArticle(title, link, desc, pubDate, source))
            }
        }

        if (results.isEmpty()) {
            val entries = doc.getElementsByTagName("entry")
            for (i in 0 until minOf(entries.length, maxItems)) {
                val el = entries.item(i) as? Element ?: continue
                val title = cleanHtml(childText(el, "title"))
                val linkNode = el.getElementsByTagName("link").item(0) as? Element
                val link = linkNode?.getAttribute("href").orEmpty().ifBlank { childText(el, "link") }.trim()
                val summary = cleanHtml(childText(el, "summary").ifBlank { childText(el, "content") }).take(320)
                val updated = childText(el, "updated").ifBlank { childText(el, "published") }.trim()
                if (title.isNotBlank() && link.isNotBlank()) {
                    results.add(RssArticle(title, link, summary, updated))
                }
            }
        }
        return results
    }

    private fun parseWithRegexFallback(xml: String, maxItems: Int): List<RssArticle> {
        val itemRegex = Regex("<item\\b[^>]*>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val out = mutableListOf<RssArticle>()
        for (match in itemRegex.findAll(xml).take(maxItems)) {
            val block = match.groupValues[1]
            val title = cleanHtml(extractTag(block, "title"))
            val link = extractTag(block, "link").trim()
            val desc = cleanHtml(extractTag(block, "description")).take(320)
            val pub = extractTag(block, "pubDate").trim()
            val src = cleanHtml(extractTag(block, "source"))
            if (title.isNotBlank() && link.isNotBlank()) {
                out.add(RssArticle(title, link, desc, pub, src))
            }
        }
        return out
    }

    private fun childText(el: Element, tag: String): String =
        el.getElementsByTagName(tag).item(0)?.textContent.orEmpty()

    private fun extractTag(block: String, tag: String): String {
        val r = Regex("<$tag\\b[^>]*>(.*?)</$tag>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        return r.find(block)?.groupValues?.getOrNull(1).orEmpty()
            .replace("<![CDATA[", "")
            .replace("]]>", "")
    }

    fun cleanHtml(raw: String): String = raw
        .replace("<![CDATA[", "")
        .replace("]]>", "")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}
