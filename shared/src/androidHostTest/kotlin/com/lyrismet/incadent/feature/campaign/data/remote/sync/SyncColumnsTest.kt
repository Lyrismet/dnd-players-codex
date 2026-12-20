package com.lyrismet.incadent.feature.campaign.data.remote.sync

import com.lyrismet.incadent.persistence.TestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals

// a new column of a shared table travels on its own, this list makes that a decision to keep it or add it to localOnly
class SyncColumnsTest {
    @Test
    fun `every shared table sends exactly these columns`() {
        val db = TestDatabase()
        val local = SyncLocal(db.driver, TestDatabase.FIRST_CAMPAIGN)
        val sent = SYNC_TABLES.associate { table -> table.table to local.columns(table).map { it.name } }
        assertEquals(EXPECTED, sent)
    }

    @Test
    fun `the sheet tables send exactly these columns`() {
        val db = TestDatabase()
        val local = SyncLocal(db.driver, TestDatabase.FIRST_CAMPAIGN)
        val sent = SHEET_TABLES.associate { table -> table.table to local.columns(table).map { it.name } }
        assertEquals(SHEET, sent.mapValues { it.value.size })
    }

    private companion object {
        // the column count of each sheet table, a new column fails here and is checked against SyncTables
        val SHEET =
            mapOf(
                "character_sheet" to 33,
                "character_spell" to 25,
                "character_feat" to 6,
                "character_resource" to 7,
                "item" to 9,
            )

        val EXPECTED: Map<String, List<String>> =
            mapOf(
                "species" to
                    columns(
                        "name, creature_type, vulnerabilities, notes, hit_points, facts, updated_at, deleted, edited_by, edited_at",
                    ),
                "location" to columns("name, description, parent_id, updated_at, deleted, edited_by, edited_at"),
                "npc" to
                    columns(
                        "name, status, description, race, life_state, nicknames, species_id, vulnerabilities, character_class, subclass, facts, updated_at, deleted, edited_by, edited_at",
                    ),
                "quest" to
                    columns(
                        "title, status, reward, given_by_npc_id, location_id, description, updated_at, deleted, edited_by, edited_at",
                    ),
                "party_member" to
                    columns(
                        "name, character_class, race, level, player_name, presence, hp_max, hp_current, description, fallen, temp_hp, armor_class, armor_class_from, death_saves_success, death_saves_failure, subclass, vulnerabilities, hp_max_approx, hp_bonus_per_level, last_level_gain, classes, updated_at, deleted, edited_by, edited_at",
                    ),
                "session_note" to columns("title, session_date, ended_at, created_at, updated_at, deleted"),
                "session_entry" to
                    columns(
                        "session_note_id, created_at, body, edited, updated_at, deleted, author_uid, edited_by, edited_at",
                    ),
            )

        fun columns(list: String) = list.split(", ")
    }
}
