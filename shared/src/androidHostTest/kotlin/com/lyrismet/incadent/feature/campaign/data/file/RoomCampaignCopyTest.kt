package com.lyrismet.incadent.feature.campaign.data.file

import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.persistence.TestDatabase
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// a room made from a campaign is a copy with keys of its own, the campaign it came from stays as it was
class RoomCampaignCopyTest {
    private val db = TestDatabase().also { it.addCampaign(SOURCE) }
    private val database: AppDatabase = db.database
    private val copier = RoomCampaignCopy(database) { _, _ -> byteArrayOf(7) }
    private val day = LocalDateTime.parse("2026-10-24T18:00")

    private fun npc(
        campaignId: String,
        name: String,
        originId: String,
    ): Long {
        database.npcQueries.insert(
            name,
            NpcStatus.FRIEND,
            "",
            "",
            "",
            "",
            NpcLifeState.ALIVE,
            "",
            null,
            "",
            null,
            null,
            campaignId,
            originId,
            null,
            "",
        )
        return database.npcQueries.lastInsertRowId().executeAsOne()
    }

    private fun seed(): Long {
        // an npc of another campaign first, so the ids of the source and of the copy never line up by chance
        npc(TestDatabase.FIRST_CAMPAIGN, "Filler", "filler")
        val bob = npc(SOURCE, "Bob", "bob")
        database.locationQueries.insert("Inn", "", null, null, null, SOURCE, "inn", null)
        database.sessionNoteQueries.insert("Night", day, null, 1L, SOURCE, "night")
        val session = database.sessionNoteQueries.lastInsertRowId().executeAsOne()
        database.sessionEntryQueries.insert(session, day, "met @[Bob|n:$bob]", false, false, "entry")
        return bob
    }

    private fun snapshot(campaignId: String): List<String> =
        database.npcQueries
            .selectAll(campaignId)
            .executeAsList()
            .map { "${it.id} ${it.name} ${it.origin_id}" } +
            database.locationQueries
                .selectAll(
                    campaignId,
                ).executeAsList()
                .map { "${it.id} ${it.name} ${it.origin_id}" } +
            database.sessionEntryQueries
                .selectAll(
                    campaignId,
                ).executeAsList()
                .map { "${it.id} ${it.body} ${it.origin_id}" }

    @Test
    fun `the copy gets new keys for every record`() {
        seed()

        val copy = copier.copy(SOURCE, "Room")

        val keys = listOf("bob", "inn", "night", "entry", "origin-$SOURCE")
        val copied =
            database.npcQueries
                .selectAll(copy)
                .executeAsList()
                .map { it.origin_id } +
                database.locationQueries
                    .selectAll(copy)
                    .executeAsList()
                    .map { it.origin_id } +
                database.sessionNoteQueries
                    .selectAll(copy)
                    .executeAsList()
                    .map { it.origin_id } +
                database.sessionEntryQueries
                    .selectAll(copy)
                    .executeAsList()
                    .map { it.origin_id } +
                listOfNotNull(database.campaignQueries.selectOriginId(copy).executeAsOneOrNull())
        assertEquals(5, copied.size)
        assertTrue(copied.none { it in keys || it.isBlank() }, "$copied")
        assertEquals(copied.size, copied.toSet().size)
    }

    @Test
    fun `a mention in a copied note points at the copied record`() {
        val bob = seed()

        val copy = copier.copy(SOURCE, "Room")

        val copiedBob =
            database.npcQueries
                .selectAll(copy)
                .executeAsList()
                .single()
                .id
        assertNotEquals(bob, copiedBob)
        val body =
            database.sessionEntryQueries
                .selectAll(copy)
                .executeAsList()
                .single()
                .body
        assertEquals("met @[Bob|n:$copiedBob]", body)
    }

    @Test
    fun `the source campaign stays as it was`() {
        seed()
        val before = snapshot(SOURCE)

        val copy = copier.copy(SOURCE, "Room")

        assertEquals(before, snapshot(SOURCE))
        assertEquals("Room", database.campaignQueries.selectName(copy).executeAsOne())
        assertEquals("Campaign $SOURCE", database.campaignQueries.selectName(SOURCE).executeAsOne())
    }

    private companion object {
        const val SOURCE = "source"
    }
}
