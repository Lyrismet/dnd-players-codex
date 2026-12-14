package com.lyrismet.incadent.persistence

import app.cash.sqldelight.db.QueryResult
import com.lyrismet.incadent.feature.codex.data.CharacterFeatRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterResourceRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterSheetRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterSpellRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.LocationRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.NpcRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.PartyRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.PartySheetBackupImpl
import com.lyrismet.incadent.feature.codex.data.QuestRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.SpeciesRepositoryImpl
import com.lyrismet.incadent.feature.codex.domain.model.CharacterResource
import com.lyrismet.incadent.feature.codex.domain.model.CreatureType
import com.lyrismet.incadent.feature.codex.domain.model.Location
import com.lyrismet.incadent.feature.codex.domain.model.Npc
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.model.Quest
import com.lyrismet.incadent.feature.codex.domain.model.QuestStatus
import com.lyrismet.incadent.feature.codex.domain.model.Species
import com.lyrismet.incadent.feature.codex.domain.repository.HiddenCharacters
import com.lyrismet.incadent.feature.session.data.SessionEntryRepositoryImpl
import com.lyrismet.incadent.feature.session.data.SessionNoteRepositoryImpl
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SoftDeleteTest {
    private val db = TestDatabase()
    private val npcs = NpcRepositoryImpl(db.database, db.current)
    private val quests = QuestRepositoryImpl(db.database, db.current)
    private val places = LocationRepositoryImpl(db.database, db.current)
    private val notes = SessionNoteRepositoryImpl(db.database, db.current)
    private val entries = SessionEntryRepositoryImpl(db.database, db.current)
    private val species = SpeciesRepositoryImpl(db.database, db.current)
    private val party = PartyRepositoryImpl(db.database, db.current, HiddenCharacters.None)
    private val resources = CharacterResourceRepositoryImpl(db.database, db.current)
    private val backup =
        PartySheetBackupImpl(
            CharacterSheetRepositoryImpl(db.database, db.current),
            resources,
            CharacterSpellRepositoryImpl(db.database, db.current),
            CharacterFeatRepositoryImpl(db.database, db.current),
        )

    private fun npc(
        name: String,
        placeIds: List<Long> = emptyList(),
    ) = Npc(0, name, NpcStatus.NEUTRAL, NpcLifeState.ALIVE, "", placeIds, "")

    private fun count(sql: String): Long =
        db.driver
            .executeQuery(
                null,
                sql,
                { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null) },
                0,
            ).value ?: 0L

    @Test
    fun `a deleted npc leaves the lists and its links but keeps its row`() =
        runTest {
            val placeId = places.upsert(Location(0, "Inn", ""))
            val npcId = npcs.upsert(npc("Bob", listOf(placeId)))
            val questId = quests.upsert(Quest(0, "Find", QuestStatus.ACTIVE, "", npcId, null, ""))

            npcs.delete(npcId)

            assertTrue(npcs.observeAll().first().isEmpty())
            assertNull(npcs.getById(npcId))
            assertEquals(1L, count("SELECT COUNT(*) FROM npc WHERE deleted = 1"))
            assertEquals(0L, count("SELECT COUNT(*) FROM npc_location"))
            assertNull(quests.getById(questId)?.givenByNpcId)
            assertEquals(1L, count("SELECT COUNT(*) FROM deleted_origin WHERE kind = 'NPC'"))
        }

    @Test
    fun `undo puts a deleted npc back under its id and key`() =
        runTest {
            val npcId = npcs.upsert(npc("Bob"))
            val stored = npcs.getById(npcId) ?: error("stored")

            npcs.delete(npcId)
            val restoredId = npcs.upsert(stored)

            assertEquals(npcId, restoredId)
            assertEquals(listOf(stored.originId), npcs.observeAll().first().map { it.originId })
            assertEquals(1L, count("SELECT COUNT(*) FROM npc"))
            assertEquals(0L, count("SELECT COUNT(*) FROM deleted_origin"))
        }

    @Test
    fun `a deleted session hides its notes and undo brings both back`() =
        runTest {
            val note = SessionNote(0, "One", LocalDateTime(2026, 1, 1, 12, 0), null)
            val noteId = notes.upsert(note)
            entries.add(noteId, "kept")
            val stored = notes.getById(noteId) ?: error("stored")
            val before = entries.observeForSession(noteId).first()

            notes.delete(noteId)

            assertTrue(notes.observeAll().first().isEmpty())
            assertTrue(entries.observeAll().first().isEmpty())
            assertEquals(1L, count("SELECT COUNT(*) FROM session_entry WHERE deleted = 1"))

            // the session list undo writes the note under a fresh id and its entries under their old ones
            val newId = notes.upsert(stored.copy(id = 0))
            before.forEach { entries.restore(it.copy(sessionNoteId = newId)) }

            assertEquals(listOf(stored.originId), notes.observeAll().first().map { it.originId })
            assertEquals(listOf("kept"), entries.observeAll().first().map { it.body })
            assertEquals(1L, count("SELECT COUNT(*) FROM session_note"))
        }

    @Test
    fun `a deleted entry comes back with undo`() =
        runTest {
            val noteId = notes.upsert(SessionNote(0, "One", LocalDateTime(2026, 1, 1, 12, 0), null))
            entries.add(noteId, "kept")
            val entry = entries.observeForSession(noteId).first().single()

            entries.delete(entry.id)
            assertTrue(entries.observeForSession(noteId).first().isEmpty())

            entries.restore(entry)
            assertEquals(listOf(entry), entries.observeForSession(noteId).first())
        }

    @Test
    fun `a new row gets a key and an edit time and an edit moves the time`() =
        runTest {
            val placeId = places.upsert(Location(0, "Inn", ""))
            assertNotEquals(0L, count("SELECT updated_at FROM location WHERE id = $placeId"))
            db.driver.execute(null, "UPDATE location SET updated_at = 1 WHERE id = $placeId", 0)

            places.upsert(Location(placeId, "Tavern", ""))

            assertTrue(count("SELECT updated_at FROM location WHERE id = $placeId") > 1L)
            assertEquals(1L, count("SELECT COUNT(*) FROM location WHERE origin_id != ''"))
        }

    @Test
    fun `a deleted place species and member unlink what pointed at them and the member comes back with the sheet`() =
        runTest {
            val town = places.upsert(Location(0, "Town", ""))
            val inn = places.upsert(Location(0, "Inn", "", parentId = town))
            val questId = quests.upsert(Quest(0, "Find", QuestStatus.ACTIVE, "", null, town, ""))
            val wolf = species.upsert(Species(0, "Wolf", CreatureType.BEAST))
            val npcId = npcs.upsert(npc("Bob").copy(speciesId = wolf))
            val lira =
                party.upsert(
                    PartyMember(
                        id = 0,
                        name = "Lira",
                        characterClass = "Wizard",
                        race = "",
                        level = 5,
                        playerName = "",
                        isPlayerCharacter = true,
                        presence = PartyPresence.IN,
                        hpMax = 28,
                        hpCurrent = 22,
                        description = "",
                    ),
                )
            resources.upsert(lira, CharacterResource(0, "Rage", max = 2, current = 2))
            val stored = party.getById(lira) ?: error("stored")
            val sheet = backup.capture(lira)

            places.delete(town)
            species.delete(wolf)
            party.delete(lira)

            assertNull(places.getById(inn)?.parentId)
            assertNull(quests.getById(questId)?.locationId)
            assertNull(npcs.getById(npcId)?.speciesId)
            assertTrue(party.observeAll().first().isEmpty())
            assertEquals(0L, count("SELECT COUNT(*) FROM character_resource"))

            val restored = party.upsert(stored)
            backup.restore(restored, sheet)
            assertEquals(lira, restored)
            assertEquals(listOf("Rage"), resources.observe(lira).first().map { it.name })
        }
}
