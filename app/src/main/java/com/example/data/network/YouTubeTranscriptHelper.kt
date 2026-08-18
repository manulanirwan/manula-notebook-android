package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class ExtractedYouTubeContent(
    val videoId: String,
    val videoUrl: String,
    val title: String,
    val authorName: String = "",
    val thumbnailUrl: String = "",
    val transcriptText: String = "",
    val isTranscriptAvailable: Boolean = false
)

class YouTubeTranscriptHelper {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun extractVideoId(url: String): String? {
        val patterns = listOf(
            "(?:v=|\\/v\\/|youtu\\.be\\/|\\/embed\\/|\\/shorts\\/)([a-zA-Z0-9_-]{11})",
            "^([a-zA-Z0-9_-]{11})$"
        )
        for (patternStr in patterns) {
            val pattern = Pattern.compile(patternStr)
            val matcher = pattern.matcher(url)
            if (matcher.find()) {
                return matcher.group(1)
            }
        }
        return null
    }

    suspend fun fetchVideoDetails(url: String): Result<ExtractedYouTubeContent> = withContext(Dispatchers.IO) {
        try {
            val videoId = extractVideoId(url)
                ?: return@withContext Result.failure(Exception("Invalid YouTube URL or Video ID."))

            val canonicalUrl = "https://www.youtube.com/watch?v=$videoId"
            val oembedUrl = "https://www.youtube.com/oembed?url=$canonicalUrl&format=json"

            var title = "YouTube Video ($videoId)"
            var author = "YouTube Creator"
            var thumbnail = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

            try {
                val oembedRequest = Request.Builder().url(oembedUrl).build()
                client.newCall(oembedRequest).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        val json = JSONObject(body)
                        title = json.optString("title", title)
                        author = json.optString("author_name", author)
                        thumbnail = json.optString("thumbnail_url", thumbnail)
                    }
                }
            } catch (e: Exception) {
                // Continue with fallback video metadata
            }

            // Attempt to retrieve captions or watch page transcript
            var transcript = ""
            var hasTranscript = false
            try {
                val watchRequest = Request.Builder()
                    .url(canonicalUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .build()
                client.newCall(watchRequest).execute().use { response ->
                    if (response.isSuccessful) {
                        val pageHtml = response.body?.string() ?: ""
                        // Look for timedtext caption tracks in player response
                        val captionTrackMatcher = Pattern.compile("\"captionTracks\":\\[\\{\"baseUrl\":\"(https:[^\"\\\\]+)\"")
                            .matcher(pageHtml)
                        if (captionTrackMatcher.find()) {
                            val rawCaptionUrl = captionTrackMatcher.group(1)
                                ?.replace("\\u0026", "&")
                                ?.replace("\\/", "/")
                            if (rawCaptionUrl != null) {
                                val captionRequest = Request.Builder().url(rawCaptionUrl).build()
                                client.newCall(captionRequest).execute().use { capResp ->
                                    if (capResp.isSuccessful) {
                                        val capXml = capResp.body?.string() ?: ""
                                        // Parse <text> tags
                                        val textMatcher = Pattern.compile("<text[^>]*>(.*?)</text>")
                                            .matcher(capXml)
                                        val sb = StringBuilder()
                                        while (textMatcher.find()) {
                                            val segment = textMatcher.group(1)
                                                ?.replace("&amp;", "&")
                                                ?.replace("&quot;", "\"")
                                                ?.replace("&#39;", "'")
                                                ?.replace("&lt;", "<")
                                                ?.replace("&gt;", ">")
                                                ?: ""
                                            sb.append(segment).append(" ")
                                        }
                                        val extractedCap = sb.toString().trim()
                                        if (extractedCap.isNotBlank()) {
                                            transcript = extractedCap
                                            hasTranscript = true
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // Transcript retrieval fallback
            }

            val finalTranscript = if (hasTranscript) {
                transcript
            } else {
                "Source: YouTube Video\nTitle: $title\nChannel: $author\nURL: $canonicalUrl\n\n[Note: Auto-captions were not directly accessible for this video. Use video metadata and research context for question answering.]"
            }

            Result.success(
                ExtractedYouTubeContent(
                    videoId = videoId,
                    videoUrl = canonicalUrl,
                    title = title,
                    authorName = author,
                    thumbnailUrl = thumbnail,
                    transcriptText = finalTranscript,
                    isTranscriptAvailable = hasTranscript
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
