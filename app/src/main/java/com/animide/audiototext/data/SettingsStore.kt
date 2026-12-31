package com.animide.audiototext.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ExportFormat(val extension: String, val label: String, val mimeType: String) {
    TXT("txt", "Plain Text (.txt)", "text/plain"),
    SRT("srt", "Subtitles (.srt)", "application/x-subrip"),
    PDF("pdf", "Document (.pdf)", "application/pdf"),
}

data class AppSettings(
    val isDarkTheme: Boolean = false,
    val defaultLanguageCode: String = "en",
    val autoDetectLanguage: Boolean = false,
    val defaultExportFormat: ExportFormat = ExportFormat.TXT,
    val isProUnlocked: Boolean = false,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("audio_to_text_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun readSettings(): AppSettings = AppSettings(
        isDarkTheme = prefs.getBoolean("dark_theme", false),
        defaultLanguageCode = prefs.getString("default_lang", "en") ?: "en",
        autoDetectLanguage = prefs.getBoolean("auto_detect_lang", false),
        defaultExportFormat = ExportFormat.entries.firstOrNull {
            it.name == prefs.getString("export_format", ExportFormat.TXT.name)
        } ?: ExportFormat.TXT,
        isProUnlocked = prefs.getBoolean("pro_unlocked", false),
    )

    fun setDarkTheme(dark: Boolean) {
        prefs.edit().putBoolean("dark_theme", dark).apply()
        _settings.value = _settings.value.copy(isDarkTheme = dark)
    }

    fun setDefaultLanguage(code: String) {
        prefs.edit().putString("default_lang", code).apply()
        _settings.value = _settings.value.copy(defaultLanguageCode = code)
    }

    fun setAutoDetectLanguage(enabled: Boolean) {
        prefs.edit().putBoolean("auto_detect_lang", enabled).apply()
        _settings.value = _settings.value.copy(autoDetectLanguage = enabled)
    }

    fun setDefaultExportFormat(format: ExportFormat) {
        prefs.edit().putString("export_format", format.name).apply()
        _settings.value = _settings.value.copy(defaultExportFormat = format)
    }
}
