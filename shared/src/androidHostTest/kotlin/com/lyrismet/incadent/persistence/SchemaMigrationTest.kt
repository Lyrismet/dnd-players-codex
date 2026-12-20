package com.lyrismet.incadent.persistence

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lyrismet.incadent.db.AppDatabase
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class SchemaMigrationTest {
    @Test
    fun `migrating the first schema keeps the rows and adds the indexes`() {
        val file = File.createTempFile("schema-v1", ".db")
        File("src/commonMain/sqldelight/databases/1.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        driver.execute(null, "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'Old', 1, 1)", 0)
        driver.execute(
            null,
            "INSERT INTO session_note(id, title, session_date, created_at, campaign_id) VALUES (1, 'S', '2026-01-01T00:00', 1, 'c')",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO session_entry(session_note_id, created_at, body) VALUES (1, '2026-01-01T00:01', 'kept')",
            0,
        )

        AppDatabase.Schema.migrate(driver, 1, AppDatabase.Schema.version)

        assertEquals("kept", driver.single("SELECT body FROM session_entry"))
        assertEquals(
            "combat_campaign_id",
            driver.single("SELECT name FROM sqlite_master WHERE name = 'combat_campaign_id'"),
        )
        assertEquals(
            "session_entry(session_note_id, created_at)",
            driver
                .single(
                    "SELECT sql FROM sqlite_master WHERE name = 'session_entry_session_note_id'",
                )?.substringAfter(" ON "),
        )
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the second schema gives every row its own origin id and keeps the data`() {
        val file = File.createTempFile("schema-v2", ".db")
        File("src/commonMain/sqldelight/databases/2.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c1', 'One', 1, 1), ('c2', 'Two', 1, 1)",
            "INSERT INTO species(name, creature_type, campaign_id) VALUES ('Wolf', 'BEAST', 'c1'), ('Bear', 'BEAST', 'c1')",
            "INSERT INTO location(name, description, campaign_id) VALUES ('Town', '', 'c1'), ('Inn', '', 'c1')",
            "INSERT INTO npc(name, status, description, campaign_id) VALUES ('Bob', 'FRIEND', '', 'c1'), ('Ann', 'FRIEND', '', 'c1')",
            "INSERT INTO quest(title, status, reward, campaign_id) VALUES ('Find', 'ACTIVE', '', 'c1'), ('Lose', 'ACTIVE', '', 'c1')",
            "INSERT INTO party_member(name, campaign_id) VALUES ('Hero', 'c1'), ('Cleric', 'c1')",
            "INSERT INTO session_note(id, title, session_date, created_at, campaign_id) VALUES (1, 'A', '2026-01-01T00:00', 1, 'c1'), (2, 'B', '2026-01-02T00:00', 1, 'c1')",
            "INSERT INTO session_entry(session_note_id, created_at, body) VALUES (1, '2026-01-01T00:01', 'x'), (1, '2026-01-01T00:02', 'y')",
            "INSERT INTO combat(phase, started_at, campaign_id) VALUES ('FINISHED', '2026-01-01T00:00', 'c1'), ('FINISHED', '2026-01-01T00:00', 'c1')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 2, AppDatabase.Schema.version)

        listOf(
            "campaign",
            "species",
            "location",
            "npc",
            "quest",
            "party_member",
            "session_note",
            "session_entry",
            "combat",
        ).forEach { table ->
            assertEquals(
                "2",
                driver.single("SELECT COUNT(DISTINCT origin_id) FROM $table WHERE origin_id != ''"),
                "$table keeps its two rows and gives each its own origin id",
            )
            assertEquals("32", driver.single("SELECT MIN(length(origin_id)) FROM $table"), table)
        }
        assertEquals("Bob", driver.single("SELECT name FROM npc ORDER BY id LIMIT 1"))
        assertEquals("y", driver.single("SELECT body FROM session_entry ORDER BY id DESC LIMIT 1"))
        assertEquals("origin_alias", driver.single("SELECT name FROM sqlite_master WHERE name = 'origin_alias'"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the third schema keeps the records and adds the refusals table`() {
        val file = File.createTempFile("schema-v3", ".db")
        File("src/commonMain/sqldelight/databases/3.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        driver.execute(null, "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'Old', 1, 1)", 0)
        driver.execute(
            null,
            "INSERT INTO npc(name, status, description, campaign_id) VALUES ('Bob', 'FRIEND', 'kept', 'c')",
            0,
        )

        AppDatabase.Schema.migrate(driver, 3, AppDatabase.Schema.version)

        assertEquals("kept", driver.single("SELECT description FROM npc"))
        driver.execute(null, "INSERT INTO link_suggestion_dismissal VALUES ('c', 'NPC', 1, 'LOCATION', 2)", 0)
        assertEquals("1", driver.single("SELECT COUNT(*) FROM link_suggestion_dismissal"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the fourth schema keeps the species and their types`() {
        val file = File.createTempFile("schema-v4", ".db")
        File("src/commonMain/sqldelight/databases/4.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        driver.execute(null, "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'Old', 1, 1)", 0)
        driver.execute(null, "INSERT INTO species(name, creature_type, campaign_id) VALUES ('Wolf', 'BEAST', 'c')", 0)

        AppDatabase.Schema.migrate(driver, 4, AppDatabase.Schema.version)

        assertEquals("BEAST", driver.single("SELECT creature_type FROM species"))
        assertEquals(null, driver.single("SELECT custom_type_id FROM species"))
        driver.execute(null, "INSERT INTO creature_type(id, name, campaign_id) VALUES (1, 'x', 'c')", 0)
        driver.execute(null, "UPDATE species SET custom_type_id = 1", 0)
        assertEquals("1", driver.single("SELECT custom_type_id FROM species"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the sixth schema keeps the records and adds an empty item table`() {
        val file = File.createTempFile("schema-v6", ".db")
        File("src/commonMain/sqldelight/databases/6.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        driver.execute(null, "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'Old', 1, 1)", 0)
        driver.execute(
            null,
            "INSERT INTO npc(name, status, description, campaign_id) VALUES ('Bob', 'FRIEND', 'kept', 'c')",
            0,
        )

        AppDatabase.Schema.migrate(driver, 6, AppDatabase.Schema.version)

        assertEquals("kept", driver.single("SELECT description FROM npc"))
        assertEquals("0", driver.single("SELECT COUNT(*) FROM item"))
        driver.execute(null, "INSERT INTO item(name, campaign_id) VALUES ('Potion', 'c')", 0)
        assertEquals("1", driver.single("SELECT quantity FROM item"))
        assertEquals("GOLD", driver.single("SELECT coin FROM item"))
        driver.close()
        file.delete()
    }

    private fun SqlDriver.single(sql: String): String? =
        executeQuery(
            null,
            sql,
            { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) },
            0,
        ).value

    @Test
    fun `migrating the fifth schema keeps the records and starts the list of deleted ones`() {
        val file = File.createTempFile("schema-v5", ".db")
        File("src/commonMain/sqldelight/databases/5.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO npc(name, status, description, campaign_id, origin_id) VALUES ('Bob', 'FRIEND', '', 'c', 'bob'), ('Ann', 'FRIEND', '', 'c', 'ann')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 5, AppDatabase.Schema.version)

        assertEquals("2", driver.single("SELECT COUNT(*) FROM npc"))
        assertEquals("0", driver.single("SELECT COUNT(*) FROM deleted_origin"))
        driver.execute(null, "DELETE FROM npc WHERE name = 'Bob'", 0)
        assertEquals("bob", driver.single("SELECT origin_id FROM deleted_origin WHERE kind = 'NPC'"))
        driver.execute(
            null,
            "INSERT INTO npc(name, status, description, campaign_id, origin_id) VALUES ('Bob', 'FRIEND', '', 'c', 'bob')",
            0,
        )
        assertEquals("0", driver.single("SELECT COUNT(*) FROM deleted_origin"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the seventh schema keeps the items and remembers a deleted one`() {
        val file = File.createTempFile("schema-v7", ".db")
        File("src/commonMain/sqldelight/databases/7.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO item(name, campaign_id, origin_id) VALUES ('Potion', 'c', 'potion')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 7, AppDatabase.Schema.version)

        assertEquals("Potion", driver.single("SELECT name FROM item"))
        assertEquals("0", driver.single("SELECT COUNT(*) FROM deleted_origin"))
        driver.execute(null, "DELETE FROM item", 0)
        assertEquals("potion", driver.single("SELECT origin_id FROM deleted_origin WHERE kind = 'ITEM'"))
        driver.execute(null, "INSERT INTO item(name, campaign_id, origin_id) VALUES ('Potion', 'c', 'potion')", 0)
        assertEquals("0", driver.single("SELECT COUNT(*) FROM deleted_origin"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the eighth schema keeps the party and adds the sheet and the resources`() {
        val file = File.createTempFile("schema-v8", ".db")
        File("src/commonMain/sqldelight/databases/8.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(id, name, level, is_player_character, hp_max, hp_current, campaign_id, " +
                "origin_id) " +
                "VALUES (1, 'Lira', 5, 1, 28, 22, 'c', 'lira')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 8, AppDatabase.Schema.version)

        assertEquals("Lira", driver.single("SELECT name FROM party_member"))
        assertEquals("1", driver.single("SELECT is_player_character FROM party_member"))
        assertEquals("22", driver.single("SELECT hp_current FROM party_member"))
        assertEquals("0", driver.single("SELECT temp_hp FROM party_member"))
        assertEquals("0", driver.single("SELECT death_saves_failure FROM party_member"))
        assertEquals(null, driver.single("SELECT armor_class FROM party_member"))
        assertEquals("0", driver.single("SELECT COUNT(*) FROM character_sheet"))
        assertEquals("0", driver.single("SELECT COUNT(*) FROM character_resource"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the ninth schema keeps the sheets and adds the resources`() {
        val file = File.createTempFile("schema-v9", ".db")
        File("src/commonMain/sqldelight/databases/8.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(id, name, campaign_id, origin_id) VALUES (1, 'Lira', 'c', 'lira')",
        ).forEach { driver.execute(null, it, 0) }
        AppDatabase.Schema.migrate(driver, 8, 9)
        driver.execute(
            null,
            "INSERT INTO character_sheet(party_member_id, ability_int, coin_gold, campaign_id, origin_id) VALUES (1, 18, 34, 'c', 's')",
            0,
        )

        AppDatabase.Schema.migrate(driver, 9, AppDatabase.Schema.version)

        assertEquals("18", driver.single("SELECT ability_int FROM character_sheet"))
        assertEquals("34", driver.single("SELECT coin_gold FROM character_sheet"))
        driver.execute(
            null,
            "INSERT INTO character_resource(party_member_id, name, max_value, current_value, campaign_id, origin_id) " +
                "VALUES (1, 'Rage', 2, 2, 'c', 'r')",
            0,
        )
        assertEquals("Rage", driver.single("SELECT name FROM character_resource"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the tenth schema keeps the sheets and shows the spell tab`() {
        val file = File.createTempFile("schema-v10", ".db")
        File("src/commonMain/sqldelight/databases/10.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(id, name, campaign_id, origin_id) VALUES (1, 'Lira', 'c', 'lira')",
            "INSERT INTO character_sheet(party_member_id, ability_int, campaign_id, origin_id) " +
                "VALUES (1, 18, 'c', 's')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 10, AppDatabase.Schema.version)

        assertEquals("18", driver.single("SELECT ability_int FROM character_sheet"))
        assertEquals("0", driver.single("SELECT spells_hidden FROM character_sheet"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the eleventh schema moves the sheet subclass onto the party member and adds the npc class`() {
        val file = File.createTempFile("schema-v11", ".db")
        File("src/commonMain/sqldelight/databases/11.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(id, name, character_class, campaign_id, origin_id) " +
                "VALUES (1, 'Lira', 'Wizard', 'c', 'lira'), (2, 'Bran', 'Fighter', 'c', 'bran')",
            "INSERT INTO character_sheet(party_member_id, subclass, campaign_id, origin_id) " +
                "VALUES (1, 'Evoker', 'c', 's')",
            "INSERT INTO npc(id, name, status, description, campaign_id, origin_id) " +
                "VALUES (1, 'Old Bob', 'FRIEND', '', 'c', 'bob')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 11, AppDatabase.Schema.version)

        assertEquals("Evoker", driver.single("SELECT subclass FROM party_member WHERE id = 1"))
        assertEquals("", driver.single("SELECT subclass FROM party_member WHERE id = 2"))
        assertEquals("Wizard", driver.single("SELECT character_class FROM party_member WHERE id = 1"))
        assertEquals("Old Bob", driver.single("SELECT name FROM npc"))
        assertEquals("", driver.single("SELECT character_class FROM npc"))
        assertEquals("", driver.single("SELECT subclass FROM npc"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twelfth schema keeps the sheets and adds empty adjustments and notes`() {
        val file = File.createTempFile("schema-v12", ".db")
        File("src/commonMain/sqldelight/databases/12.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(id, name, campaign_id, origin_id) VALUES (1, 'Lira', 'c', 'lira')",
            "INSERT INTO character_sheet(party_member_id, initiative_adjustment, campaign_id, origin_id) " +
                "VALUES (1, 2, 'c', 's')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 12, AppDatabase.Schema.version)

        assertEquals("2", driver.single("SELECT initiative_adjustment FROM character_sheet"))
        assertEquals("0", driver.single("SELECT spell_dc_adjustment FROM character_sheet"))
        assertEquals("0", driver.single("SELECT spell_attack_adjustment FROM character_sheet"))
        assertEquals("", driver.single("SELECT skill_notes FROM character_sheet"))
        assertEquals("", driver.single("SELECT adjustment_notes FROM character_sheet"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the thirteenth schema keeps the participants and gives them an empty role`() {
        val file = File.createTempFile("schema-v13", ".db")
        File("src/commonMain/sqldelight/databases/13.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO combat(id, phase, started_at, campaign_id) VALUES (1, 'ONGOING', '2026-01-01T00:00', 'c')",
            "INSERT INTO combatant(combat_id, name, side, state, stance, conditions) " +
                "VALUES (1, 'Goblin', 'ENEMY', 'WHOLE', 'ENEMY', '')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 13, AppDatabase.Schema.version)

        assertEquals("Goblin", driver.single("SELECT name FROM combatant"))
        assertEquals("", driver.single("SELECT role FROM combatant"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the fourteenth schema flags the creatures that were named by hand`() {
        val file = File.createTempFile("schema-v14", ".db")
        File("src/commonMain/sqldelight/databases/14.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO species(name, creature_type, campaign_id) VALUES ('Wolf', 'BEAST', 'c')",
            "INSERT INTO combat(id, phase, started_at, campaign_id) VALUES (1, 'ONGOING', '2026-01-01T00:00', 'c')",
            "INSERT INTO combatant(combat_id, name, side, species_id, state, stance, conditions) " +
                "VALUES (1, 'Wolf', 'ENEMY', 1, 'WHOLE', 'ENEMY', ''), " +
                "(1, 'Wolf II', 'ENEMY', 1, 'WHOLE', 'ENEMY', ''), " +
                "(1, 'Grisha', 'ENEMY', 1, 'WHOLE', 'ENEMY', '')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 14, AppDatabase.Schema.version)

        assertEquals("1", driver.single("SELECT count(*) FROM combatant WHERE is_label = 1"))
        assertEquals("Grisha", driver.single("SELECT name FROM combatant WHERE is_label = 1"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the fifteenth schema turns concentration conditions into marks`() {
        val file = File.createTempFile("schema-v15", ".db")
        File("src/commonMain/sqldelight/databases/15.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO combat(id, phase, started_at, campaign_id) VALUES (1, 'ONGOING', '2026-01-01T00:00', 'c')",
            "INSERT INTO combatant(combat_id, name, side, state, stance, conditions) " +
                "VALUES (1, 'Mage', 'PARTY', 'WHOLE', 'ENEMY', 'PRONE,CONCENTRATION,HASTED'), " +
                "(1, 'Orc', 'ENEMY', 'WHOLE', 'ENEMY', 'CONCENTRATION'), " +
                "(1, 'Elf', 'ALLY', 'WHOLE', 'ENEMY', 'PRONE')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 15, AppDatabase.Schema.version)

        assertEquals("2", driver.single("SELECT count(*) FROM combatant_mark WHERE kind = 'CONCENTRATION'"))
        assertEquals("PRONE,HASTED", driver.single("SELECT conditions FROM combatant WHERE name = 'Mage'"))
        assertEquals("", driver.single("SELECT conditions FROM combatant WHERE name = 'Orc'"))
        assertEquals("PRONE", driver.single("SELECT conditions FROM combatant WHERE name = 'Elf'"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the sixteenth schema gives npcs and fighters empty facts and shields`() {
        val file = File.createTempFile("schema-v16", ".db")
        File("src/commonMain/sqldelight/databases/16.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO npc(name, status, description, vulnerabilities, campaign_id) VALUES ('Bob', 'FRIEND', 'kept', 'FIRE:IMMUNITY', 'c')",
            "INSERT INTO combat(id, phase, started_at, campaign_id) VALUES (1, 'ONGOING', '2026-01-01T00:00', 'c')",
            "INSERT INTO combatant(combat_id, name, side, state, stance, conditions) VALUES (1, 'Orc', 'ENEMY', 'WHOLE', 'ENEMY', '')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 16, AppDatabase.Schema.version)

        assertEquals("", driver.single("SELECT facts FROM npc"))
        assertEquals("FIRE:IMMUNITY", driver.single("SELECT vulnerabilities FROM npc"))
        assertEquals("", driver.single("SELECT facts FROM combatant"))
        assertEquals("", driver.single("SELECT vulnerabilities FROM combatant"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the seventeenth schema adds an empty spell list and keeps the party`() {
        val file = File.createTempFile("schema-v17", ".db")
        File("src/commonMain/sqldelight/databases/17.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, campaign_id) VALUES ('Lira', 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 17, AppDatabase.Schema.version)

        assertEquals("0", driver.single("SELECT count(*) FROM character_spell"))
        driver.execute(
            null,
            "INSERT INTO character_spell(party_member_id, name, campaign_id) VALUES (1, 'Light', 'c')",
            0,
        )
        assertEquals("0", driver.single("SELECT level FROM character_spell"))
        assertEquals("Lira", driver.single("SELECT name FROM party_member"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the eighteenth schema sorts the old casting time into a kind`() {
        val file = File.createTempFile("schema-v18", ".db")
        File("src/commonMain/sqldelight/databases/18.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, campaign_id) VALUES ('Lira', 'c')",
            "INSERT INTO character_spell(party_member_id, name, casting_time, campaign_id) VALUES (1, 'A', '', 'c')",
            "INSERT INTO character_spell(party_member_id, name, casting_time, campaign_id) VALUES (1, 'B', 'Бонусное действие', 'c')",
            "INSERT INTO character_spell(party_member_id, name, casting_time, campaign_id) VALUES (1, 'C', 'Реакция', 'c')",
            "INSERT INTO character_spell(party_member_id, name, casting_time, campaign_id) VALUES (1, 'D', '1 мин', 'c')",
            "INSERT INTO character_spell(party_member_id, name, casting_time, campaign_id) VALUES (1, 'E', '1 action', 'c')",
            "INSERT INTO character_spell(party_member_id, name, casting_time, campaign_id) VALUES (1, 'F', '1 действие', 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 18, AppDatabase.Schema.version)

        assertEquals(
            "A:ACTION:|B:BONUS:|C:REACTION:|D:LONG:1 мин|E:ACTION:|F:ACTION:",
            driver.single(
                "SELECT group_concat(name || ':' || cast_kind || ':' || casting_time, '|') FROM " +
                    "(SELECT * FROM character_spell ORDER BY name)",
            ),
        )
        assertEquals("NONE", driver.single("SELECT duration_unit FROM character_spell WHERE name = 'A'"))
        assertEquals("1", driver.single("SELECT projectiles FROM character_spell WHERE name = 'A'"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the nineteenth schema adds an empty downtime table and keeps the sessions`() {
        val file = File.createTempFile("schema-v19", ".db")
        File("src/commonMain/sqldelight/databases/19.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO session_note(id, title, session_date, created_at, campaign_id) VALUES (1, 'S', '2026-01-01T00:00', 1, 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 19, AppDatabase.Schema.version)

        assertEquals("0", driver.single("SELECT count(*) FROM downtime"))
        driver.execute(null, "INSERT INTO downtime(campaign_id, after_session_id) VALUES ('c', 1)", 0)
        assertEquals("0", driver.single("SELECT gold_delta FROM downtime"))
        assertEquals("S", driver.single("SELECT title FROM session_note"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twentieth schema gives an applied downtime its gold back`() {
        val file = File.createTempFile("schema-v20", ".db")
        File("src/commonMain/sqldelight/databases/20.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO session_note(id, title, session_date, created_at, campaign_id) VALUES (1, 'S', '2026-01-01T00:00', 1, 'c')",
            "INSERT INTO session_note(id, title, session_date, created_at, campaign_id, origin_id) VALUES (2, 'T', '2026-01-02T00:00', 1, 'c', 'o2')",
            "INSERT INTO downtime(campaign_id, after_session_id, gold_delta, applied, member_id) VALUES ('c', 1, 40, 1, 3)",
            "INSERT INTO downtime(campaign_id, after_session_id, gold_delta) VALUES ('c', 2, 50)",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 20, AppDatabase.Schema.version)

        assertEquals(
            "40|0",
            driver.single("SELECT group_concat(applied_gold, '|') FROM (SELECT * FROM downtime ORDER BY id)"),
        )
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty first schema adds worn and shields and keeps the rows`() {
        val file = File.createTempFile("schema-v21", ".db")
        File("src/commonMain/sqldelight/databases/21.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, campaign_id) VALUES ('Lira', 'c')",
            "INSERT INTO item(name, quantity, owner_kind, owner_id, campaign_id) VALUES ('Axe', 2, 'PARTY', 1, 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 21, AppDatabase.Schema.version)

        assertEquals("Axe|2|0", driver.single("SELECT name || '|' || quantity || '|' || worn FROM item"))
        assertEquals("Lira|", driver.single("SELECT name || '|' || vulnerabilities FROM party_member"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty second schema adds an empty feat table and keeps the party`() {
        val file = File.createTempFile("schema-v22", ".db")
        File("src/commonMain/sqldelight/databases/22.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, campaign_id) VALUES ('Lira', 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 22, AppDatabase.Schema.version)

        assertEquals("0", driver.single("SELECT count(*) FROM character_feat"))
        driver.execute(
            null,
            "INSERT INTO character_feat(party_member_id, name, campaign_id) VALUES (1, 'Lucky', 'c')",
            0,
        )
        assertEquals("", driver.single("SELECT source FROM character_feat"))
        assertEquals("Lira", driver.single("SELECT name FROM party_member"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty third schema adds an empty photo source and keeps the photos`() {
        val file = File.createTempFile("schema-v23", ".db")
        File("src/commonMain/sqldelight/databases/23.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, portrait, portrait_thumb, campaign_id) VALUES ('Lira', x'0102', x'01', 'c')",
            "INSERT INTO npc(name, status, description, portrait, portrait_thumb, campaign_id) VALUES ('Bob', 'NEUTRAL', '', x'03', x'03', 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 23, AppDatabase.Schema.version)

        assertEquals(
            "2|",
            driver.single("SELECT length(portrait) || '|' || ifnull(hex(photo_source), '') FROM party_member"),
        )
        assertEquals("1|", driver.single("SELECT length(portrait) || '|' || ifnull(hex(photo_source), '') FROM npc"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty fourth schema drops the learned table and keeps the fights`() {
        val file = File.createTempFile("schema-v24", ".db")
        File("src/commonMain/sqldelight/databases/24.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, portrait, portrait_thumb, campaign_id) VALUES ('Lira', x'0102', x'01', 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 24, AppDatabase.Schema.version)

        assertEquals("0", driver.single("SELECT count(*) FROM sqlite_master WHERE name = 'combat_learned'"))
        assertEquals("Lira", driver.single("SELECT name FROM party_member"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty fifth schema keeps the maximum hit points exact`() {
        val file = File.createTempFile("schema-v25", ".db")
        File("src/commonMain/sqldelight/databases/25.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, level, hp_max, hp_current, campaign_id) VALUES ('Lira', 3, 24, 20, 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 25, AppDatabase.Schema.version)

        assertEquals("24", driver.single("SELECT hp_max FROM party_member"))
        assertEquals("0", driver.single("SELECT hp_max_approx FROM party_member"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty sixth schema adds the level up numbers`() {
        val file = File.createTempFile("schema-v26", ".db")
        File("src/commonMain/sqldelight/databases/26.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, level, hp_max, hp_current, campaign_id) VALUES ('Lira', 3, 24, 20, 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 26, AppDatabase.Schema.version)

        assertEquals("Lira", driver.single("SELECT name FROM party_member"))
        assertEquals("24", driver.single("SELECT hp_max FROM party_member"))
        assertEquals("0", driver.single("SELECT hp_bonus_per_level FROM party_member"))
        assertEquals(null, driver.single("SELECT last_level_gain FROM party_member"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty seventh schema adds an empty class list and keeps the party`() {
        val file = File.createTempFile("schema-v27", ".db")
        File("src/commonMain/sqldelight/databases/27.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO party_member(name, character_class, subclass, level, campaign_id) VALUES ('Lira', 'Жрец', 'Домен жизни', 3, 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 27, AppDatabase.Schema.version)

        assertEquals("Lira", driver.single("SELECT name FROM party_member"))
        assertEquals("Жрец", driver.single("SELECT character_class FROM party_member"))
        assertEquals("3", driver.single("SELECT level FROM party_member"))
        assertEquals("", driver.single("SELECT classes FROM party_member"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty eighth schema adds empty species facts and keeps the species`() {
        val file = File.createTempFile("schema-v28", ".db")
        File("src/commonMain/sqldelight/databases/28.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO species(name, creature_type, campaign_id) VALUES ('Врас', 'UNSPECIFIED', 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 28, AppDatabase.Schema.version)

        assertEquals("Врас", driver.single("SELECT name FROM species"))
        assertEquals("", driver.single("SELECT facts FROM species"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the twenty ninth schema makes every old fight a detailed one`() {
        val file = File.createTempFile("schema-v29", ".db")
        File("src/commonMain/sqldelight/databases/29.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO combat(phase, started_at, round, outcome, campaign_id) " +
                "VALUES ('FINISHED', '2026-01-01T00:00', 4, 'VICTORY', 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 29, AppDatabase.Schema.version)

        assertEquals("4", driver.single("SELECT round FROM combat"))
        assertEquals("VICTORY", driver.single("SELECT outcome FROM combat"))
        assertEquals("DETAILED", driver.single("SELECT mode FROM combat"))
        assertEquals(null, driver.single("SELECT hp_start FROM combat"))
        assertEquals(null, driver.single("SELECT slots_start FROM combat"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the thirtieth schema gives every shared row a unique key an edit time and no delete flag`() {
        val file = File.createTempFile("schema-v30", ".db")
        File("src/commonMain/sqldelight/databases/30.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        listOf(
            "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)",
            "INSERT INTO npc(name, status, description, campaign_id, origin_id) VALUES ('Bob', 'FRIEND', '', 'c', 'kept')",
            "INSERT INTO npc(name, status, description, campaign_id) VALUES ('Ann', 'FRIEND', '', 'c')",
            "INSERT INTO session_note(id, title, session_date, created_at, campaign_id, origin_id) " +
                "VALUES (1, 'A', '2026-01-01T00:00', 1, 'c', 'a'), (2, 'B', '2026-01-02T00:00', 1, 'c', 'b')",
            "INSERT INTO session_entry(session_note_id, created_at, body, origin_id) " +
                "VALUES (1, '2026-01-01T00:01', 'x', 'same'), (2, '2026-01-02T00:01', 'y', 'same')",
            "INSERT INTO combat(id, phase, started_at, campaign_id, origin_id) VALUES (1, 'FINISHED', '2026-01-01T00:00', 'c', 'f')",
            "INSERT INTO combatant(combat_id, name, side, state, stance, conditions) " +
                "VALUES (1, 'Wolf', 'ENEMY', 'ACTIVE', 'HOSTILE', ''), (1, 'Bear', 'ENEMY', 'ACTIVE', 'HOSTILE', '')",
            "INSERT INTO combat_event(combat_id, round, kind, target_id, amount, effect, scale) " +
                "VALUES (1, 1, 'DAMAGE', 1, 3, '', ''), (1, 1, 'DAMAGE', 2, 4, '', '')",
            "INSERT INTO location(name, description, campaign_id, origin_id) VALUES ('Town', '', 'c', 't'), ('Inn', '', 'c', '')",
            "INSERT INTO quest(title, status, reward, campaign_id, origin_id) VALUES ('Find', 'ACTIVE', '', 'c', 'q'), ('Lose', 'ACTIVE', '', 'c', '')",
            "INSERT INTO species(name, creature_type, campaign_id, origin_id) VALUES ('Wolf', 'BEAST', 'c', 'w'), ('Bear', 'BEAST', 'c', '')",
            "INSERT INTO party_member(name, campaign_id, origin_id) VALUES ('Hero', 'c', 'h'), ('Cleric', 'c', '')",
            "INSERT INTO combat(id, phase, started_at, campaign_id) VALUES (2, 'FINISHED', '2026-01-02T00:00', 'c')",
        ).forEach { driver.execute(null, it, 0) }

        AppDatabase.Schema.migrate(driver, 30, AppDatabase.Schema.version)

        assertEquals("kept", driver.single("SELECT origin_id FROM npc WHERE name = 'Bob'"))
        val shared =
            listOf("npc", "location", "quest", "species", "party_member", "session_note", "session_entry", "combat")
        (shared + listOf("combatant", "combat_event")).forEach { table ->
            assertEquals(
                "2",
                driver.single("SELECT COUNT(DISTINCT origin_id) FROM $table WHERE origin_id != ''"),
                table,
            )
            assertEquals("0", driver.single("SELECT COUNT(*) FROM $table WHERE updated_at = 0"), table)
        }
        shared.forEach { table -> assertEquals("0", driver.single("SELECT SUM(deleted) FROM $table"), table) }
        assertEquals("x", driver.single("SELECT body FROM session_entry WHERE origin_id = 'same'"))
        assertEquals("", driver.single("SELECT author_uid FROM session_entry WHERE body = 'y'"))
        assertEquals(null, driver.single("SELECT previous_body FROM session_entry WHERE body = 'y'"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the thirty first schema leaves every campaign out of a room`() {
        val file = File.createTempFile("schema-v31", ".db")
        File("src/commonMain/sqldelight/databases/31.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        driver.execute(null, "INSERT INTO campaign(id, name, created_at, last_opened_at) VALUES ('c', 'One', 1, 1)", 0)

        AppDatabase.Schema.migrate(driver, 31, AppDatabase.Schema.version)

        assertEquals("One", driver.single("SELECT name FROM campaign"))
        assertEquals(null, driver.single("SELECT room_id FROM campaign"))
        assertEquals("0", driver.single("SELECT room_owner FROM campaign"))
        driver.close()
        file.delete()
    }

    @Test
    fun `migrating the thirty second schema keeps a room campaign with no gone mark`() {
        val file = File.createTempFile("schema-v32", ".db")
        File("src/commonMain/sqldelight/databases/32.db").copyTo(file, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        driver.execute(
            null,
            "INSERT INTO campaign(id, name, created_at, last_opened_at, room_id) VALUES ('c', 'One', 1, 1, 'r')",
            0,
        )

        AppDatabase.Schema.migrate(driver, 32, AppDatabase.Schema.version)

        assertEquals("r", driver.single("SELECT room_id FROM campaign"))
        assertEquals(null, driver.single("SELECT room_gone_at FROM campaign"))
        driver.close()
        file.delete()
    }
}
