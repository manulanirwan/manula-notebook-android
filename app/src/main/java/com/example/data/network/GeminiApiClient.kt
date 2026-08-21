package com.example.data.network

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class GeminiApiClient(
    private var customApiKey: String? = null,
    private var selectedModel: String = GeminiConfig.GEMINI_MODEL
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun updateConfig(apiKey: String?, model: String) {
        this.customApiKey = apiKey
        this.selectedModel = GeminiConfig.normalizeModel(model)
    }

    private fun getApiKey(): String {
        val userKey = customApiKey?.trim()
        if (!userKey.isNullOrEmpty()) {
            return userKey
        }
        return try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Throwable) {
            ""
        }
    }

    suspend fun generateContent(
        contents: List<GeminiContent>,
        systemInstruction: String? = null,
        config: GeminiGenerationConfig = GeminiGenerationConfig()
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(
                IllegalStateException("Gemini API authentication failed. Check your API key in Settings.")
            )
        }

        val activeModel = GeminiConfig.normalizeModel(selectedModel)

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$activeModel:generateContent?key=$apiKey"

            val rootJson = JSONObject()
            val contentsArray = JSONArray()
            contents.forEach { contentsArray.put(it.toJson()) }
            rootJson.put("contents", contentsArray)

            if (!systemInstruction.isNullOrBlank()) {
                val sysContent = JSONObject()
                val sysParts = JSONArray()
                sysParts.put(JSONObject().put("text", systemInstruction))
                sysContent.put("parts", sysParts)
                rootJson.put("systemInstruction", sysContent)
            }

            rootJson.put("generationConfig", config.toJson())

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = rootJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val responseBodyString = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    val rawErrorMsg = try {
                        val errorJson = JSONObject(responseBodyString).optJSONObject("error")
                        errorJson?.optString("message") ?: "HTTP ${response.code}: ${response.message}"
                    } catch (e: Exception) {
                        "HTTP ${response.code}: ${response.message}"
                    }
                    Log.e("GeminiApiClient", "API Error (${response.code}): $rawErrorMsg")

                    val friendlyError = when {
                        response.code == 401 || response.code == 403 || rawErrorMsg.contains("API_KEY_INVALID", ignoreCase = true) || rawErrorMsg.contains("API key not valid", ignoreCase = true) -> {
                            "Gemini API authentication failed. Check your API key in Settings."
                        }
                        response.code == 404 || response.code == 503 || rawErrorMsg.contains("no longer available", ignoreCase = true) || rawErrorMsg.contains("not found", ignoreCase = true) || rawErrorMsg.contains("is unavailable", ignoreCase = true) -> {
                            "Gemini 3.6 Flash is currently unavailable."
                        }
                        else -> {
                            "Gemini API Error: $rawErrorMsg"
                        }
                    }

                    return@withContext Result.failure(Exception(friendlyError))
                }

                val responseJson = JSONObject(responseBodyString)
                val candidates = responseJson.optJSONArray("candidates")
                if (candidates == null || candidates.length() == 0) {
                    val promptFeedback = responseJson.optJSONObject("promptFeedback")
                    val blockReason = promptFeedback?.optString("blockReason")
                    return@withContext Result.failure(
                        Exception(if (blockReason != null) "Response blocked: $blockReason" else "No response generated by model.")
                    )
                }

                val firstCandidate = candidates.getJSONObject(0)
                val contentObj = firstCandidate.optJSONObject("content")
                val parts = contentObj?.optJSONArray("parts")
                val stringBuilder = StringBuilder()
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)
                        val text = part.optString("text", "")
                        stringBuilder.append(text)
                    }
                }

                val resultText = stringBuilder.toString().trim()
                if (resultText.isEmpty()) {
                    Result.failure(Exception("Empty text response from Gemini."))
                } else {
                    Result.success(resultText)
                }
            }
        } catch (e: Exception) {
            Log.e("GeminiApiClient", "Network request failed", e)
            val friendlyError = when (e) {
                is UnknownHostException, is ConnectException, is SocketTimeoutException, is IOException -> {
                    "Unable to connect to Gemini API. Check your internet connection."
                }
                else -> e.message ?: "An unexpected network error occurred."
            }
            Result.failure(Exception(friendlyError))
        }
    }
}
