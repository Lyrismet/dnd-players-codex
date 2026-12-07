package com.lyrismet.incadent.feature.combat.domain.round

import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode
import com.lyrismet.incadent.feature.combat.domain.model.CombatPhase
import com.lyrismet.incadent.feature.combat.domain.preparation.FakeCombatRepository
import com.lyrismet.incadent.feature.session.presentation.detail.FakeSessionEntryRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimpleFightTest {
    private val combats = FakeCombatRepository()
    private val entries = FakeSessionEntryRepository()
    private val at = LocalDateTime.parse("2026-10-22T20:15")

    private fun mira(own: Boolean = true) =
        PartyMember(
            id = 7,
            name = "Мира",
            characterClass = "Колдун",
            race = "тифлинг",
            level = 7,
            playerName = "",
            isPlayerCharacter = own,
            presence = PartyPresence.IN,
            hpMax = 40,
            hpCurrent = 23,
            description = "",
        )

    private suspend fun simpleFight(slotsStart: Int? = 4): Long =
        combats.createSimple(null, at, simpleSeat(mira(), CharacterVitals(40, 23, tempHp = 5)), slotsStart)

    @Test
    fun `the simple fight is not offered without the own character`() {
        assertNull(listOf(mira(own = false)).ownCharacter())
        assertEquals("Мира", listOf(mira(own = false), mira()).ownCharacter()?.name)
    }

    @Test
    fun `the seat enters with the hit points of the sheet`() {
        val seat = simpleSeat(mira(), CharacterVitals(40, 23, tempHp = 5))

        assertEquals(23, seat.hpCurrent)
        assertEquals(40, seat.hpMax)
        assertEquals(5, seat.tempHp)
        assertEquals(7L, seat.partyMemberId)
    }

    @Test
    fun `the line tells the rounds the hit points and the spent slots`() =
        runTest {
            val id = simpleFight()
            val member = combats.get(id).combatants.single()
            combats.updateCombatant(member.copy(hpCurrent = 9))
            combats.setTurn(id, 4, 0)

            val line = combats.get(id).simpleLine(slotsNow = 2)

            assertEquals(SimpleFightLine(rounds = 4, hpStart = 23, hpEnd = 9, slotsSpent = 2), line)
        }

    @Test
    fun `the line has no slots when none were spent or counted`() =
        runTest {
            assertEquals(0, combats.get(simpleFight()).simpleLine(slotsNow = 4).slotsSpent)
            assertEquals(0, combats.get(simpleFight(slotsStart = null)).simpleLine(slotsNow = 1).slotsSpent)
            // slots given back in the fight never make a negative count
            assertEquals(0, combats.get(simpleFight(slotsStart = 1)).simpleLine(slotsNow = 3).slotsSpent)
        }

    @Test
    fun `a new round gives the reaction back`() =
        runTest {
            val id = simpleFight()
            val member = combats.get(id).combatants.single()
            combats.updateCombatant(member.copy(reactionAvailable = false))

            RoundActions(combats).next(combats.get(id), setOf(member.id))

            val after = combats.get(id)
            assertEquals(2, after.round)
            assertTrue(after.combatants.single().reactionAvailable)
        }

    @Test
    fun `the end writes one note and its undo brings the fight back`() =
        runTest {
            val id = simpleFight()

            val undo = SimpleFightEnd(combats, entries).finish(combats.get(id), 12, "Бой · 1 раунд", at)

            assertEquals(CombatPhase.FINISHED, combats.get(id).phase)
            assertNull(combats.get(id).outcome)
            assertEquals(12L, combats.get(id).sessionNoteId)
            assertEquals(listOf("Бой · 1 раунд"), entries.all.map { it.body })

            undo()

            assertEquals(CombatPhase.ONGOING, combats.get(id).phase)
            assertEquals(CombatMode.SIMPLE, combats.get(id).mode)
            assertNull(combats.get(id).sessionNoteId)
            assertTrue(entries.all.isEmpty())
        }
}
