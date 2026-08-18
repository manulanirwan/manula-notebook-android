package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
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
    val selectedModel: String = "gemini-3.5-flash",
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
        val model = prefs.getString("selected_model", "gemini-3.5-flash") ?: "gemini-3.5-flash"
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
        prefs.edit().putString("selected_model", model).apply()
        _preferences.value = _preferences.value.copy(selectedModel = model)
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
