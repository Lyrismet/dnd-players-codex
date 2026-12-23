package com.lyrismet.incadent.core.preferences

import android.content.Context
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.SharedPreferencesSettings

// listed in the backup rules of androidApp
internal const val SETTINGS_FILE_NAME = "dnd_players_codex_settings"

actual class SettingsFactory(
    private val context: Context,
) {
    actual fun createSettings(): ObservableSettings =
        SharedPreferencesSettings(context.getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE))
}
