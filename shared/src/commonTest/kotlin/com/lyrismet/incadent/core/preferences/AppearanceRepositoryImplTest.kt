package com.lyrismet.incadent.core.preferences

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppearanceRepositoryImplTest {
    @Test
    fun `accent defaults to gold and round-trips the chosen colour`() =
        runTest {
            val repository = AppearanceRepositoryImpl(MapSettings())
            assertEquals(AccentColor.GOLD, repository.observeAccent().first())

            repository.setAccent(AccentColor.TURQUOISE)

            assertEquals(AccentColor.TURQUOISE, repository.observeAccent().first())
        }

    @Test
    fun `the accent survives a restart`() =
        runTest {
            val settings = MapSettings()
            AppearanceRepositoryImpl(settings).setAccent(AccentColor.AMETHYST)

            assertEquals(AccentColor.AMETHYST, AppearanceRepositoryImpl(settings).observeAccent().first())
        }

    @Test
    fun `unknown stored accent falls back to gold`() =
        runTest {
            val repository = AppearanceRepositoryImpl(MapSettings("accent" to "bogus"))

            assertEquals(AccentColor.GOLD, repository.observeAccent().first())
        }

    @Test
    fun `magic colour defaults to arcana and survives a restart`() =
        runTest {
            val settings = MapSettings()
            assertEquals(MagicColor.ARCANA, AppearanceRepositoryImpl(settings).observeMagicColor().first())

            AppearanceRepositoryImpl(settings).setMagicColor(MagicColor.RUBY)

            assertEquals(MagicColor.RUBY, AppearanceRepositoryImpl(settings).observeMagicColor().first())
        }

    @Test
    fun `unknown stored magic colour falls back to arcana`() =
        runTest {
            val repository = AppearanceRepositoryImpl(MapSettings("magic_color" to "bogus"))

            assertEquals(MagicColor.ARCANA, repository.observeMagicColor().first())
        }
}
