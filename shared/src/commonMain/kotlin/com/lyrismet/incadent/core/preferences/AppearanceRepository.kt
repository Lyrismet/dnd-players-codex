package com.lyrismet.incadent.core.preferences

import kotlinx.coroutines.flow.Flow

/** how the app looks on this device - kept apart from the other preferences, it is not a campaign record */
interface AppearanceRepository {
    fun observeAccent(): Flow<AccentColor>

    fun setAccent(accent: AccentColor)

    fun observeMagicColor(): Flow<MagicColor>

    fun setMagicColor(magic: MagicColor)
}
