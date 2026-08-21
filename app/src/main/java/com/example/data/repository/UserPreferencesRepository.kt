package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.network.GeminiConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserPreferences(
    val customApiKey: String = "",
    val selectedModel: String = GeminiConfig.GEMINI_MODEL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: Float = 1.0f,
    val ttsSpeed: Float = 1.0f
)

class UserPreferencesRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("manula_notebook_prefs", Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    private fun loadPreferences(): UserPreferences {
        val apiKey = prefs.getString("custom_api_key", "") ?: ""
        val rawModel = prefs.getString("selected_model", GeminiConfig.GEMINI_MODEL) ?: GeminiConfig.GEMINI_MODEL
        val model = GeminiConfig.normalizeModel(rawModel)

        // Automatically migrate legacy model in stored preferences
        if (rawModel != model) {
            prefs.edit().putString("selected_model", model).apply()
        }

        val themeStr = prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val themeMode = try { ThemeMode.valueOf(themeStr) } catch (e: Exception) { ThemeMode.SYSTEM }
        val fontScale = prefs.getFloat("font_scale", 1.0f)
        val ttsSpeed = prefs.getFloat("tts_speed", 1.0f)

        return UserPreferences(
            customApiKey = apiKey,
            selectedModel = model,
            themeMode = themeMode,
            fontScale = fontScale,
            ttsSpeed = ttsSpeed
        )
    }

    fun setCustomApiKey(key: String) {
        prefs.edit().putString("custom_api_key", key.trim()).apply()
        _preferences.value = _preferences.value.copy(customApiKey = key.trim())
    }

    fun setSelectedModel(model: String) {
        val normalized = GeminiConfig.normalizeModel(model)
        prefs.edit().putString("selected_model", normalized).apply()
        _preferences.value = _preferences.value.copy(selectedModel = normalized)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    fun setFontScale(scale: Float) {
        prefs.edit().putFloat("font_scale", scale).apply()
        _preferences.value = _preferences.value.copy(fontScale = scale)
    }

    fun setTtsSpeed(speed: Float) {
        prefs.edit().putFloat("tts_speed", speed).apply()
        _preferences.value = _preferences.value.copy(ttsSpeed = speed)
    }

    fun clearAllData() {
        prefs.edit().clear().apply()
        _preferences.value = loadPreferences()
    }
}
