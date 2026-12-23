package com.lyrismet.incadent.feature.codex.presentation.party

import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.feature.codex.presentation.summary.FakePartyRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerCharacterPickerTest {
    @Test
    fun `a created character joins the party as the player's own`() =
        runTest {
            val party = FakePartyRepository()
            PlayerCharacterPicker(party, AppPreferencesRepositoryImpl(MapSettings())).create(this, "Кайра")
            advanceUntilIdle()
            val member = party.observeAll().first().single()
            assertEquals("Кайра" to true, member.name to member.isPlayerCharacter)
            assertEquals("", member.characterClass)
        }
}
