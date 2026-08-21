package com.example.data.network

object GeminiConfig {
    const val GEMINI_MODEL = "gemini-3.6-flash"
    const val GEMINI_MODEL_PATH = "models/gemini-3.6-flash"
    const val GEMINI_MODEL_DISPLAY_NAME = "Gemini 3.6 Flash (Recommended - Fast & Grounded)"

    const val GEMINI_PRO_MODEL = "gemini-3.1-pro-preview"
    const val GEMINI_PRO_MODEL_PATH = "models/gemini-3.1-pro-preview"
    const val GEMINI_PRO_MODEL_DISPLAY_NAME = "Gemini 3.1 Pro (Deep Research Reasoning)"

    val AVAILABLE_MODELS = listOf(
        GEMINI_MODEL to GEMINI_MODEL_DISPLAY_NAME,
        GEMINI_PRO_MODEL to GEMINI_PRO_MODEL_DISPLAY_NAME
    )

    /**
     * Normalizes and automatically migrates any legacy or obsolete model configurations
     * (such as gemini-2.5-flash, gemini-2.5-pro, etc.) to gemini-3.6-flash.
     */
    fun normalizeModel(modelName: String?): String {
        if (modelName.isNullOrBlank()) return GEMINI_MODEL
        val trimmed = modelName.trim().removePrefix("models/")
        return when {
            trimmed.contains("2.5") || trimmed == "gemini-2.5-flash" || trimmed == "gemini-2.5-pro" || trimmed == "gemini-3.5-flash" -> GEMINI_MODEL
            trimmed == GEMINI_PRO_MODEL || trimmed == "gemini-3.1-pro-preview" -> GEMINI_PRO_MODEL
            trimmed == GEMINI_MODEL -> GEMINI_MODEL
            else -> GEMINI_MODEL
        }
    }
}
