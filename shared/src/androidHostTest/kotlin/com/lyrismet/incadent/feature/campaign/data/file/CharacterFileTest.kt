package com.lyrismet.incadent.feature.campaign.data.file

import com.lyrismet.incadent.core.file.MemoryFile
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.campaign.domain.exchange.characterSelection
import com.lyrismet.incadent.feature.campaign.domain.model.ExportMode
import com.lyrismet.incadent.feature.campaign.domain.model.RecordSelection
import com.lyrismet.incadent.feature.codex.domain.model.Ability
import com.lyrismet.incadent.feature.codex.domain.model.Coin
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.persistence.TestDatabase
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// the file a member saves on leaving brings the sheet back onto the same card of the room
class CharacterFileTest {
    private val db = TestDatabase().also { it.addCampaign(ROOM) }
    private val database: AppDatabase = db.database

    private fun member(
        campaignId: String,
        name: String,
        mine: Boolean,
    ): Long {
        database.partyMemberQueries.insert(
            name,
            "Колдун",
            "Тифлинг",
            "",
            7,
            "",
            mine,
            PartyPresence.IN,
            40,
            31,
            "",
            null,
            null,
            campaignId,
            "$campaignId-$name",
            "",
            null,
            "",
        )
        return database.partyMemberQueries.lastInsertRowId().executeAsOne()
    }

    private fun item(
        campaignId: String,
        name: String,
        owner: Long,
    ) {
        database.itemQueries.insert(
            name,
            2,
            5,
            Coin.GOLD,
            EntityKind.PARTY,
            owner,
            "",
            null,
            null,
            campaignId,
            "$owner-$name",
            true,
            null,
        )
    }

    // a bare jpeg header that reads as 16 by 32 pixels
    private val jpeg =
        byteArrayOf(-1, -40, -1, -64, 0, 17, 8, 0, 32, 0, 16, 3, 1, 34, 0, 2, 17, 1, 3, 17, 1, -1, -39)

    private fun sheetOf(memberId: Long) = readSheetRecords(database, memberId, 1)

    private fun export(memberId: Long): MemoryFile {
        val graph = CampaignExporter(database).catalog(HOME).graph
        return MemoryFile().also { CampaignExporter(database).write(HOME, characterSelection(memberId, graph), it) }
    }

    @Test
    fun `a character file brings the sheet the magic the counters and the things back to the room card`() {
        val mira = member(HOME, "Мира", mine = true)
        member(HOME, "Торвальд", mine = false)
        writeSheetRecord(database, HOME, mira, FileRecord.Sheet(0, abilities = mapOf(Ability.CHARISMA to 18)))
        writeSheetRecord(database, HOME, mira, FileRecord.Resource(0, "Ки", max = 3, current = 1))
        writeSheetRecord(database, HOME, mira, FileRecord.Spell(0, "Misty Step", 2))
        item(HOME, "Кинжал", mira)
        val dagger = database.itemQueries.lastInsertRowId().executeAsOne()
        database.itemQueries.setPhoto(jpeg, byteArrayOf(1), null, dagger)
        val file = export(mira)

        val card = member(ROOM, "Мира", mine = false)
        item(ROOM, "Старый плащ", card)
        val records = assertNotNull(readCharacterRecords(origin(file)))
        assertEquals("Мира", records.summary.name)
        attachCharacter(database, ROOM, card, records) { _, _ -> byteArrayOf(7) }

        val sheet = sheetOf(card)
        assertEquals(18, sheet.filterIsInstance<FileRecord.Sheet>().single().abilities[Ability.CHARISMA])
        assertEquals(1, sheet.filterIsInstance<FileRecord.Resource>().single { it.name == "Ки" }.current)
        assertEquals("Misty Step", sheet.filterIsInstance<FileRecord.Spell>().single().name)
        val things = database.itemQueries.selectAll(ROOM).executeAsList()
        assertEquals(listOf("Кинжал"), things.map { it.name })
        assertEquals(card, things.single().owner_id)
        assertTrue(things.single().worn)
        assertContentEquals(
            jpeg,
            database.itemQueries
                .selectPhoto(things.single().id)
                .executeAsOne()
                .photo,
        )
        assertContentEquals(byteArrayOf(7), things.single().photo_thumb)
    }

    @Test
    fun `a file of a campaign with no single character has nothing to attach`() {
        member(HOME, "Мира", mine = false)
        member(HOME, "Торвальд", mine = false)
        val party = CampaignExporter(database).catalog(HOME).options.party
        val all = RecordSelection(party = party.map { it.id }.toSet(), mode = ExportMode.SELF)
        val file = MemoryFile().also { CampaignExporter(database).write(HOME, all, it) }
        assertNull(readCharacterRecords(origin(file)))
    }

    companion object {
        const val HOME = TestDatabase.FIRST_CAMPAIGN
        const val ROOM = TestDatabase.SECOND_CAMPAIGN
    }
}
