package com.lyrismet.incadent.feature.combat.data

import com.lyrismet.incadent.feature.codex.data.NpcRepositoryImpl
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.model.Npc
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.combat.domain.model.CombatCondition
import com.lyrismet.incadent.feature.combat.domain.model.CombatEvent
import com.lyrismet.incadent.feature.combat.domain.model.CombatEventKind
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.lyrismet.incadent.feature.combat.domain.model.CombatPhase
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.model.CombatState
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.model.HitEffect
import com.lyrismet.incadent.feature.combat.domain.model.MarkKind
import com.lyrismet.incadent.persistence.TestDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CombatRepositoryTest {
    private val db = TestDatabase()
    private val repository = CombatRepositoryImpl(db.database, db.current)

    private companion object {
        val STARTED_AT = LocalDateTime.parse("2026-10-22T20:15")
    }

    private fun goblin() =
        Combatant(
            id = 0,
            name = "Гоблин",
            side = CombatSide.ENEMY,
            npcId = null,
            speciesId = null,
            partyMemberId = null,
            enteredWhole = true,
            state = CombatState.WHOLE,
            joinedRound = 1,
            deathSuccesses = 0,
            deathFailures = 0,
        )

    @Test
    fun `a simple fight starts at once with its one participant and what it began with`() =
        runTest {
            val id = repository.createSimple(null, STARTED_AT, goblin().copy(hpCurrent = 23, hpMax = 40), 4)
            val combat = assertNotNull(repository.observe(id).first())
            assertEquals(CombatPhase.ONGOING, combat.phase)
            assertEquals(CombatMode.SIMPLE, combat.mode)
            assertEquals(23, combat.hpStart)
            assertEquals(4, combat.slotsStart)
            assertEquals(listOf("Гоблин"), combat.combatants.map { it.name })
        }

    @Test
    fun `a simple fight ends without an outcome and its undo brings it back`() =
        runTest {
            val id = repository.createSimple(null, STARTED_AT, goblin(), null)
            repository.attachToSession(id, null)
            repository.finish(id, null, STARTED_AT)
            assertEquals(CombatPhase.FINISHED, assertNotNull(repository.observe(id).first()).phase)

            repository.reopen(id, null)

            val combat = assertNotNull(repository.observe(id).first())
            assertEquals(CombatPhase.ONGOING, combat.phase)
            assertNull(combat.outcome)
            assertNull(combat.finishedAt)
        }

    @Test
    fun `a new combat starts at round one without an outcome`() =
        runTest {
            val id = repository.create(sessionNoteId = null, startedAt = STARTED_AT)
            val combat = assertNotNull(repository.observe(id).first())
            assertEquals(1, combat.round)
            assertEquals(CombatPhase.PREPARING, combat.phase)
            assertEquals(STARTED_AT, combat.startedAt)
            assertNull(combat.outcome)
        }

    @Test
    fun `combatants and events round trip`() =
        runTest {
            val combatId = repository.create(null, STARTED_AT)
            val targetId = repository.addCombatant(combatId, goblin())
            repository.addEvent(
                combatId,
                CombatEvent(0, 1, CombatEventKind.DAMAGE, null, targetId, 7, DamageType.FIRE, HitEffect.HALF, null),
            )
            val stored =
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
            repository.updateCombatant(
                stored.copy(
                    state = CombatState.BLOODIED,
                    deathSuccesses = 2,
                    deathFailures = 1,
                    conditions = setOf(CombatCondition.PRONE),
                    note = "хромает",
                ),
            )
            repository.setTurn(combatId, 3, 1)
            repository.finish(combatId, CombatOutcome.RETREAT, STARTED_AT)

            val combat = assertNotNull(repository.observe(combatId).first())
            assertEquals(3, combat.round)
            assertEquals(CombatOutcome.RETREAT, combat.outcome)
            assertEquals(CombatPhase.FINISHED, combat.phase)
            assertEquals(1, combat.turn)

            repository.setOutcome(combatId, CombatOutcome.VICTORY)
            val corrected = assertNotNull(repository.observe(combatId).first())
            assertEquals(CombatOutcome.VICTORY, corrected.outcome)
            assertEquals(combat.finishedAt, corrected.finishedAt)
            val member = combat.combatants.single()
            assertEquals(CombatState.BLOODIED, member.state)
            assertEquals(setOf(CombatCondition.PRONE), member.conditions)
            assertEquals("хромает", member.note)
            assertEquals(2, member.deathSuccesses)
            val event = combat.events.single()
            assertEquals(DamageType.FIRE, event.damageType)
            assertEquals(HitEffect.HALF, event.effect)
            assertEquals(7, event.amount)
        }

    @Test
    fun `record writes the members and the events together`() =
        runTest {
            val combatId = repository.create(null, STARTED_AT)
            val targetId = repository.addCombatant(combatId, goblin())
            val stored =
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
            val event =
                CombatEvent(0, 1, CombatEventKind.DAMAGE, null, targetId, 5, DamageType.FIRE, HitEffect.FULL, null)

            repository.record(combatId, listOf(stored.copy(state = CombatState.BLOODIED)), listOf(event))

            val combat = assertNotNull(repository.observe(combatId).first())
            assertEquals(CombatState.BLOODIED, combat.combatants.single().state)
            assertEquals(1, combat.events.size)
        }

    @Test
    fun `record leaves the members untouched when an event cannot be written`() =
        runTest {
            val combatId = repository.create(null, STARTED_AT)
            val targetId = repository.addCombatant(combatId, goblin())
            val stored =
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
            val broken =
                CombatEvent(
                    0,
                    1,
                    CombatEventKind.DAMAGE,
                    null,
                    targetId + 100,
                    5,
                    DamageType.FIRE,
                    HitEffect.FULL,
                    null,
                )

            runCatching {
                repository.record(
                    combatId,
                    listOf(stored.copy(state = CombatState.BLOODIED)),
                    listOf(broken),
                )
            }

            val combat = assertNotNull(repository.observe(combatId).first())
            assertEquals(CombatState.WHOLE, combat.combatants.single().state)
            assertTrue(combat.events.isEmpty())
        }

    @Test
    fun `deleting a combat removes its combatants and events`() =
        runTest {
            val combatId = repository.create(null, STARTED_AT)
            val targetId = repository.addCombatant(combatId, goblin())
            repository.addEvent(
                combatId,
                CombatEvent(0, 1, CombatEventKind.HEAL, null, targetId, 3, null, HitEffect.FULL, null),
            )
            repository.delete(combatId)
            assertTrue(repository.observeAll().first().isEmpty())
            assertNull(repository.observe(combatId).first())
        }

    @Test
    fun `a damage term keeps its raw number and can be recounted`() =
        runTest {
            val combatId = repository.create(null, STARTED_AT)
            val targetId = repository.addCombatant(combatId, goblin())
            val event =
                CombatEvent(
                    0,
                    1,
                    CombatEventKind.DAMAGE,
                    null,
                    targetId,
                    12,
                    DamageType.FIRE,
                    HitEffect.FULL,
                    null,
                    hit = 1,
                    raw = 12,
                )
            val eventId = repository.addEvent(combatId, event)
            repository.updateTerm(eventId, 6, HitEffect.HALF)
            val stored = assertNotNull(repository.observe(combatId).first()).events.single()
            assertEquals(12, stored.raw)
            assertEquals(6, stored.amount)
            assertEquals(HitEffect.HALF, stored.effect)
            assertEquals(1, stored.hit)
        }

    @Test
    fun `combats are scoped to the open campaign`() =
        runTest {
            val id = repository.create(null, STARTED_AT)
            db.addCampaign(TestDatabase.SECOND_CAMPAIGN)
            db.current.open(TestDatabase.SECOND_CAMPAIGN)
            assertTrue(repository.observeAll().first().isEmpty())
            assertNull(repository.observe(id).first())
        }

    @Test
    fun `the role of a fighter is stored and set apart from the rest`() =
        runTest {
            val combatId = repository.create(null, STARTED_AT)
            val id = repository.addCombatant(combatId, goblin().copy(role = "Плут"))
            assertEquals(
                "Плут",
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
                    .role,
            )

            repository.setRole(id, "Плут · Убийца")
            val stored =
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
            assertEquals("Плут · Убийца", stored.role)
            repository.updateCombatant(stored.copy(note = "ранен"))
            assertEquals(
                "Плут · Убийца",
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
                    .role,
            )
        }

    @Test
    fun `a fighter linked to an npc answers to the name of the codex and follows its rename`() =
        runTest {
            val npcs = NpcRepositoryImpl(db.database, db.current)
            val npcId = npcs.upsert(Npc(0, "Вазгар", NpcStatus.ENEMY, NpcLifeState.ALIVE, "", emptyList(), ""))
            val combatId = repository.create(null, STARTED_AT)
            val id = repository.addCombatant(combatId, goblin().copy(name = "Гоблин II"))
            repository.linkNpc(id, npcId, "Вазгар")
            assertEquals(
                "Вазгар",
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
                    .name,
            )

            npcs.getById(npcId)?.let { npcs.upsert(it.copy(name = "Вазгар Рыжий")) }

            assertEquals(
                "Вазгар Рыжий",
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
                    .name,
            )
            assertEquals(
                "Вазгар Рыжий",
                repository
                    .observeAll()
                    .first()
                    .single()
                    .combatants
                    .single()
                    .name,
            )
        }

    @Test
    fun `a fighter without a link keeps the name it has`() =
        runTest {
            val combatId = repository.create(null, STARTED_AT)
            repository.addCombatant(combatId, goblin().copy(name = "Гоблин II"))
            assertEquals(
                "Гоблин II",
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
                    .name,
            )
        }

    @Test
    fun `a new concentration replaces the old one and other marks stay`() =
        runTest {
            val combatId = repository.create(null, STARTED_AT)
            val id = repository.addCombatant(combatId, goblin())
            repository.addMark(id, MarkKind.CONCENTRATION, "Bless", 10, 1)
            repository.addMark(id, MarkKind.FACT, "AC 12", null, 1)
            repository.addMark(id, MarkKind.CONCENTRATION, "Haste", null, 2)
            val marks =
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .single()
                    .marks
            assertEquals(listOf("AC 12", "Haste"), marks.map { it.text })
        }

    @Test
    fun `custom conditions are listed for the campaign and marks go with the fighter`() =
        runTest {
            repository.addCustomCondition("Cursed")
            assertEquals(listOf("Cursed"), repository.observeCustomConditions().first().map { it.name })
            val combatId = repository.create(null, STARTED_AT)
            val id = repository.addCombatant(combatId, goblin())
            repository.addMark(id, MarkKind.CUSTOM, "Cursed", null, 1)
            repository.removeCombatant(id)
            assertTrue(
                repository
                    .observe(combatId)
                    .first()!!
                    .combatants
                    .isEmpty(),
            )
        }
}
