package com.fleur.store.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val username: String = "fleurdeur",
    val themeMode: String = "system",
    val dynamicColor: Boolean = true,
    val amoled: Boolean = false,
    val animations: Boolean = true,
    val iconStyle: String = "rounded",
    val showForks: Boolean = false,
    val showArchived: Boolean = false,
    val showNoRelease: Boolean = false,
    val showPrerelease: Boolean = false,
    val wifiOnly: Boolean = false,
    val autoUpdate: Boolean = false,
    val updateHours: Int = 6,
    val onboardingDone: Boolean = false,
    val sort: String = "recent",
    val languageFilter: String? = null,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("fleur_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putString("username", next.username)
            .putString("themeMode", next.themeMode)
            .putBoolean("dynamicColor", next.dynamicColor)
            .putBoolean("amoled", next.amoled)
            .putBoolean("animations", next.animations)
            .putString("iconStyle", next.iconStyle)
            .putBoolean("showForks", next.showForks)
            .putBoolean("showArchived", next.showArchived)
            .putBoolean("showNoRelease", next.showNoRelease)
            .putBoolean("showPrerelease", next.showPrerelease)
            .putBoolean("wifiOnly", next.wifiOnly)
            .putBoolean("autoUpdate", next.autoUpdate)
            .putInt("updateHours", next.updateHours)
            .putBoolean("onboardingDone", next.onboardingDone)
            .putString("sort", next.sort)
            .putString("languageFilter", next.languageFilter)
            .apply()
        _settings.value = next
    }

    fun setUsername(value: String) {
        val clean = value.trim().trimStart('@').ifBlank { "fleurdeur" }
        update { it.copy(username = clean) }
    }

    fun completeOnboarding(username: String) {
        val clean = username.trim().trimStart('@').ifBlank { "fleurdeur" }
        update { it.copy(username = clean, onboardingDone = true) }
    }

    fun reset() {
        prefs.edit().clear().apply()
        _settings.value = AppSettings()
    }

    private fun load(): AppSettings = AppSettings(
        username = prefs.getString("username", null)?.takeIf { it.isNotBlank() } ?: "fleurdeur",
        themeMode = prefs.getString("themeMode", "system") ?: "system",
        dynamicColor = prefs.getBoolean("dynamicColor", true),
        amoled = prefs.getBoolean("amoled", false),
        animations = prefs.getBoolean("animations", true),
        iconStyle = prefs.getString("iconStyle", "rounded") ?: "rounded",
        showForks = prefs.getBoolean("showForks", false),
        showArchived = prefs.getBoolean("showArchived", false),
        showNoRelease = prefs.getBoolean("showNoRelease", false),
        showPrerelease = prefs.getBoolean("showPrerelease", false),
        wifiOnly = prefs.getBoolean("wifiOnly", false),
        autoUpdate = prefs.getBoolean("autoUpdate", false),
        updateHours = prefs.getInt("updateHours", 6).coerceIn(1, 24),
        onboardingDone = prefs.getBoolean("onboardingDone", false),
        sort = prefs.getString("sort", "recent") ?: "recent",
        languageFilter = prefs.getString("languageFilter", null),
    )
}