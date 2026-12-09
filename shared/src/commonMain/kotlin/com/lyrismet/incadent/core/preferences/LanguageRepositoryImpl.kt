package com.lyrismet.incadent.core.preferences

import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.LanguageRepository
import com.lyrismet.incadent.core.preferences.deviceLanguageTag
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getStringFlow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val KEY_LANGUAGE = "app_language"

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class LanguageRepositoryImpl(
    private val settings: ObservableSettings,
) : LanguageRepository {
    init {
        // the language is picked once and kept, later device or app updates never change it
        if (!settings.hasKey(KEY_LANGUAGE)) {
            settings.putString(
                KEY_LANGUAGE,
                firstLanguage(deviceLanguageTag(), upgrading = settings.keys.isNotEmpty()).tag,
            )
        }
    }

    @OptIn(ExperimentalSettingsApi::class)
    override fun observeLanguage(): Flow<AppLanguage> =
        settings.getStringFlow(KEY_LANGUAGE, AppLanguage.RUSSIAN.tag).map { tag ->
            AppLanguage.entries.find { it.tag == tag } ?: AppLanguage.RUSSIAN
        }

    override fun setLanguage(language: AppLanguage) {
        settings.putString(KEY_LANGUAGE, language.tag)
    }
}

/** the device language on a fresh install, what an older version showed when [upgrading] without a stored choice */
internal fun firstLanguage(
    deviceTag: String,
    upgrading: Boolean,
): AppLanguage {
    val device = AppLanguage.entries.find { it.tag == deviceTag } ?: return AppLanguage.RUSSIAN
    // versions before the new languages knew only Russian and English
    val shownBefore = device == AppLanguage.RUSSIAN || device == AppLanguage.ENGLISH
    return if (upgrading && !shownBefore) AppLanguage.RUSSIAN else device
}
