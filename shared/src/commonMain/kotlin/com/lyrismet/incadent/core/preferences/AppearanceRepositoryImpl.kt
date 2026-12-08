package com.lyrismet.incadent.core.preferences

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getStringFlow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val KEY_ACCENT = "accent"

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AppearanceRepositoryImpl(
    private val settings: ObservableSettings,
) : AppearanceRepository {
    @OptIn(ExperimentalSettingsApi::class)
    override fun observeAccent(): Flow<AccentColor> =
        settings.getStringFlow(KEY_ACCENT, AccentColor.GOLD.tag).map { tag ->
            AccentColor.entries.find { it.tag == tag } ?: AccentColor.GOLD
        }

    override fun setAccent(accent: AccentColor) {
        settings.putString(KEY_ACCENT, accent.tag)
    }
}
