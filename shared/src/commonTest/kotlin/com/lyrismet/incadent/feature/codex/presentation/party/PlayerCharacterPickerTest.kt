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
            val picker = PlayerCharacterPicker(party, AppPreferencesRepositoryImpl(MapSettings()))
            picker.create(this, "Кайра")
            advanceUntilIdle()
            val member = party.observeAll().first().single()
            assertEquals("Кайра" to true, member.name to member.isPlayerCharacter)
            assertEquals("", member.characterClass)
            // the "me" screen opens this character's sheet to be filled in
            assertEquals(member.id, picker.pendingFill.value)
        }
}
