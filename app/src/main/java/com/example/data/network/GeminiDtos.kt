package com.example.data.network

import org.json.JSONArray
import org.json.JSONObject

data class GeminiPart(
    val text: String? = null,
    val inlineDataMimeType: String? = null,
    val inlineDataBase64: String? = null
) {
    fun toJson(): JSONObject {
        val json = JSONObject()
        if (text != null) {
            json.put("text", text)
        }
        if (inlineDataMimeType != null && inlineDataBase64 != null) {
            val inlineData = JSONObject()
            inlineData.put("mimeType", inlineDataMimeType)
            inlineData.put("data", inlineDataBase64)
            json.put("inlineData", inlineData)
        }
        return json
    }
}

data class GeminiContent(
    val role: String = "user",
    val parts: List<GeminiPart>
) {
    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("role", role)
        val partsArray = JSONArray()
        parts.forEach { partsArray.put(it.toJson()) }
        json.put("parts", partsArray)
        return json
    }
}

data class GeminiGenerationConfig(
    val temperature: Float = 0.4f,
    val topP: Float = 0.95f,
    val topK: Int = 40,
    val maxOutputTokens: Int = 4096,
    val responseMimeType: String? = null
) {
    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("temperature", temperature.toDouble())
        json.put("topP", topP.toDouble())
        json.put("topK", topK)
        json.put("maxOutputTokens", maxOutputTokens)
        if (responseMimeType != null) {
            json.put("responseMimeType", responseMimeType)
        }
        return json
    }
}
