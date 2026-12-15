package com.lyrismet.incadent.feature.codex.data

import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.domain.model.Npc
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.persistence.TestDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecordEditRepositoryTest {
    private val db = TestDatabase()
    private val npcs = NpcRepositoryImpl(db.database, db.current)
    private val edits = RecordEditRepositoryImpl(db.database, db.driver, db.current)

    private suspend fun npcWithEdit(previous: String): Long {
        val id =
            npcs.upsert(
                Npc(
                    id = 0,
                    name = "Bob",
                    status = NpcStatus.NEUTRAL,
                    lifeState = NpcLifeState.ALIVE,
                    description = "a baker",
                    locationIds = emptyList(),
                    race = "",
                ),
            )
        db.driver.execute(null, "UPDATE npc SET edited_by = 'uid-b', previous_fields = ? WHERE id = ?", 2) {
            bindString(0, previous)
            bindLong(1, id)
        }
        return id
    }

    @Test
    fun `a record changed by someone is listed with the values it replaced`() =
        runTest {
            val id = npcWithEdit("""{"description":"a smith"}""")

            val edit = edits.observe().first().getValue(EntityKind.NPC to id)

            assertEquals("uid-b", edit.editedBy)
            assertEquals(mapOf("description" to "a smith"), edit.previous)
        }

    @Test
    fun `reverting brings the old values back and a second revert undoes it`() =
        runTest {
            val id = npcWithEdit("""{"description":"a smith","status":"FRIEND"}""")

            edits.revert(EntityKind.NPC, id)
            val reverted = checkNotNull(npcs.getById(id))
            assertEquals("a smith", reverted.description)
            assertEquals(NpcStatus.FRIEND, reverted.status)

            edits.revert(EntityKind.NPC, id)
            val undone = checkNotNull(npcs.getById(id))
            assertEquals("a baker", undone.description)
            assertEquals(NpcStatus.NEUTRAL, undone.status)
        }

    @Test
    fun `a revert takes the editor off the record`() =
        runTest {
            val id = npcWithEdit("""{"description":"a smith"}""")

            edits.revert(EntityKind.NPC, id)

            assertTrue(edits.observe().first().isEmpty())
        }

    @Test
    fun `a column the table does not have is never written`() =
        runTest {
            val id = npcWithEdit("""{"nope":"x","id":"99","description":"a smith"}""")

            edits.revert(EntityKind.NPC, id)

            assertEquals("a smith", npcs.getById(id)?.description)
            assertEquals(id, npcs.getById(id)?.id)
        }
}
