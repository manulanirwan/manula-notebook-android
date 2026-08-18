package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class ExtractedWebContent(
    val url: String,
    val title: String,
    val text: String,
    val metaDescription: String = ""
)

class WebExtractor {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun extract(url: String): Result<ExtractedWebContent> = withContext(Dispatchers.IO) {
        try {
            val normalizedUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) {
                "https://$url"
            } else {
                url
            }

            val request = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 8.1.0; Vivo Y93) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/100.0.0.0 Mobile Safari/537.36")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Failed to fetch webpage: HTTP ${response.code}"))
                }

                val html = response.body?.string() ?: ""
                if (html.isBlank()) {
                    return@withContext Result.failure(Exception("Webpage content is empty."))
                }

                val title = extractTag(html, "<title>(.*?)</title>")
                    ?: extractTag(html, "<meta property=\"og:title\" content=\"(.*?)\"")
                    ?: normalizedUrl

                val description = extractTag(html, "<meta name=\"description\" content=\"(.*?)\"")
                    ?: extractTag(html, "<meta property=\"og:description\" content=\"(.*?)\"")
                    ?: ""

                // Clean HTML: Remove scripts, styles, comments, and tags
                var cleaned = html
                    .replace(Regex("(?is)<script.*?</script>"), " ")
                    .replace(Regex("(?is)<style.*?</style>"), " ")
                    .replace(Regex("(?is)<nav.*?</nav>"), " ")
                    .replace(Regex("(?is)<footer.*?</footer>"), " ")
                    .replace(Regex("(?is)<header.*?</header>"), " ")
                    .replace(Regex("(?is)<!--.*?-->"), " ")
                    .replace(Regex("(?is)<br\\s*/?>"), "\n")
                    .replace(Regex("(?is)</p>"), "\n\n")
                    .replace(Regex("(?is)</li>"), "\n")
                    .replace(Regex("<[^>]+>"), " ")
                    .replace("&nbsp;", " ")
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace(Regex("[ \\t]+"), " ")
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()

                if (cleaned.length > 25000) {
                    cleaned = cleaned.substring(0, 25000) + "\n\n[Content truncated for mobile performance]"
                }

                Result.success(
                    ExtractedWebContent(
                        url = normalizedUrl,
                        title = title.replace(Regex("<[^>]+>"), "").trim(),
                        text = cleaned,
                        metaDescription = description
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractTag(html: String, patternString: String): String? {
        val pattern = Pattern.compile(patternString, Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
        val matcher = pattern.matcher(html)
        return if (matcher.find()) {
            matcher.group(1)?.trim()
        } else {
            null
        }
    }
}
