package com.cndrih.aigaming.data

import android.text.Html
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLDecoder
import java.util.Base64
import java.nio.charset.StandardCharsets
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Keyless public-web discovery using the ordinary Bing RSS search surface.
 *
 * This is a discovery adapter, not a sports-data provider. Search results are returned
 * as source-linked evidence for the configured model to interpret. It does not bypass
 * logins, paywalls, robots restrictions or other website access controls.
 */
class PublicWebSearchClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val pageHttp = http.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()
    suspend fun search(query: String, freshness: String? = null): List<SportsWebSource> =
        withContext(Dispatchers.IO) {
            require(query.isNotBlank() && query.length <= 600) {
                "Search query must contain 1–600 characters."
            }
            val searchText = buildString {
                append(query.trim())
                when (freshness) {
                    "pd" -> append(" published today")
                    "pw" -> append(" published this week")
                    "pm" -> append(" published this month")
                }
            }
            val url = "https://www.bing.com/search".toHttpUrlOrNull()!!
                .newBuilder()
                .addQueryParameter("format", "rss")
                .addQueryParameter("q", searchText)
                .addQueryParameter("setlang", "en")
                .addQueryParameter("cc", "us")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/rss+xml, application/xml;q=0.9, text/xml;q=0.8")
                .header("User-Agent", "AIGaming-Android/1.0 (public sports research)")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Public web search returned HTTP ${response.code}.")
                }
                val rows = parseRss(body)
                if (rows.isEmpty()) {
                    throw IllegalStateException("Public web search returned no readable results. Try again later.")
                }
                rows.distinctBy { it.url }.take(8).mapIndexed { index, source ->
                    // Snippets remain available for all eight sources; only the two best
                    // results receive a bounded public-page text fetch.
                    val pageText = if (index < 2) fetchPublicPageText(source.url) else null
                    if (pageText.isNullOrBlank()) source
                    else source.copy(snippets = (source.snippets + pageText).distinct().take(3))
                }
            }
        }

    /** Fetches ordinary public HTML result pages; blocked or non-HTML pages remain snippet-only. */
    private fun fetchPublicPageText(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/html,application/xhtml+xml;q=0.9")
            .header("User-Agent", "AIGaming-Android/1.0 (public sports research)")
            .get()
            .build()
        pageHttp.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val contentType = response.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
            if (!contentType.contains("text/html") && !contentType.contains("application/xhtml")) return@use null
            val html = response.body?.string()?.take(500_000).orEmpty()
            if (html.isBlank()) return@use null
            val mainText = html
                .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
                .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
                .replace(Regex("(?is)<noscript[^>]*>.*?</noscript>"), " ")
            Html.fromHtml(mainText, Html.FROM_HTML_MODE_COMPACT).toString()
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(6000)
                .takeIf { it.length > 80 }
        }
    }.getOrNull()

    private fun parseRss(xml: String): List<SportsWebSource> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))
        val rows = mutableListOf<SportsWebSource>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name.equals("item", true)) {
                parseItem(parser)?.let(rows::add)
            }
            event = parser.next()
        }
        return rows
    }

    /** Parser enters at <item> and returns positioned immediately after </item>. */
    private fun parseItem(parser: XmlPullParser): SportsWebSource? {
        var title = ""
        var link = ""
        var description = ""
        var published = ""
        var depth = 1
        while (depth > 0) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> {
                    if (depth == 1) {
                        when (parser.name.lowercase(Locale.ROOT)) {
                            "title" -> title = parser.nextText()
                            "link" -> link = parser.nextText()
                            "description" -> description = parser.nextText()
                            "pubdate" -> published = parser.nextText()
                            else -> depth++
                        }
                    } else {
                        depth++
                    }
                }
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.END_DOCUMENT -> depth = 0
            }
        }
        val safeUrl = normalizeResultUrl(link) ?: return null
        val cleanTitle = cleanText(title).take(240)
        val cleanDescription = cleanText(description).take(1800)
        if (cleanTitle.isBlank() && cleanDescription.isBlank()) return null
        return SportsWebSource(
            url = safeUrl,
            title = cleanTitle,
            domain = safeUrl.substringAfter("://").substringBefore('/').removePrefix("www."),
            fetchedAtEpochMs = parsePublishedAt(published),
            snippets = listOf(cleanDescription).filter { it.isNotBlank() }
        )
    }

    private fun normalizeResultUrl(value: String): String? {
        val decodedInput = runCatching { URLDecoder.decode(value.trim(), StandardCharsets.UTF_8.name()) }
            .getOrDefault(value.trim())
        val url = decodedInput.toHttpUrlOrNull() ?: return null
        if (url.scheme != "https") return null
        val host = url.host.lowercase(Locale.ROOT)

        val destinationUrl = if (host.endsWith("bing.com") || host.endsWith("microsoft.com")) {
            val encoded = url.queryParameter("u") ?: url.queryParameter("url") ?: return null
            val destination = if (encoded.startsWith("a1")) {
                val base64 = encoded.drop(2).let { value ->
                    value + "=".repeat((4 - value.length % 4) % 4)
                }
                runCatching {
                    String(Base64.getUrlDecoder().decode(base64), StandardCharsets.UTF_8)
                }.getOrNull() ?: return null
            } else {
                runCatching { URLDecoder.decode(encoded, StandardCharsets.UTF_8.name()) }
                    .getOrDefault(encoded)
            }
            destination.toHttpUrlOrNull() ?: return null
        } else {
            url
        }
        if (destinationUrl.scheme != "https") return null
        val destinationHost = destinationUrl.host.lowercase(Locale.ROOT)
        if (isPrivateOrLocalHost(destinationHost)) return null
        if (destinationHost.endsWith("bing.com") || destinationHost.endsWith("microsoft.com")) return null
        return destinationUrl.toString()
    }

    private fun isPrivateOrLocalHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".localhost") ||
            host.startsWith("127.") || host.startsWith("10.") ||
            host.startsWith("192.168.") || host == "0.0.0.0" ||
            host.startsWith("169.254.") ||
            (host.startsWith("172.") &&
                (host.substringAfter("172.").substringBefore('.').toIntOrNull()?.let { it in 16..31 } == true))
        ) return true
        // Reject IPv6 loopback, unspecified, unique-local and link-local destinations.
        if (host.contains(':')) {
            val normalized = host.lowercase(Locale.ROOT)
            return normalized == "::" || normalized == "::1" ||
                normalized.startsWith("fc") || normalized.startsWith("fd") ||
                normalized.startsWith("fe80")
        }
        return false
    }

    private fun parsePublishedAt(value: String): Long? =
        runCatching {
            ZonedDateTime.parse(value.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
        }.getOrNull()

    private fun cleanText(value: String): String = value
        .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
        .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&quot;", "\"", ignoreCase = true)
        .replace("&#39;", "'", ignoreCase = true)
        .replace(Regex("\\s+"), " ")
        .trim()
}
