package com.lyrismet.incadent.feature.campaign.data.file

import com.lyrismet.incadent.core.file.MemoryFile
import com.lyrismet.incadent.feature.campaign.domain.exchange.characterSelection
import com.lyrismet.incadent.feature.campaign.domain.model.ConflictMode
import com.lyrismet.incadent.feature.campaign.domain.model.ImportRequest
import com.lyrismet.incadent.feature.campaign.domain.model.ImportTarget
import com.lyrismet.incadent.feature.campaign.presentation.exchange.CompareAnswers
import com.lyrismet.incadent.feature.campaign.presentation.exchange.buildCompare
import com.lyrismet.incadent.feature.codex.domain.model.Ability
import com.lyrismet.incadent.persistence.TestDatabase
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// one character goes out of its campaign as a file and comes into another one or a new one
class CharacterFileTest {
    private val db = TestDatabase().also { it.addCampaign(OTHER) }
    private val database = db.database
    private val importer = CampaignImporter(database) { _, _ -> byteArrayOf(7) }

    private fun export(): MemoryFile {
        val mira = database.addMember(HOME, "Мира", mine = true)
        val other = database.addMember(HOME, "Торвальд", mine = false)
        writeSheetRecord(database, HOME, mira, FileRecord.Sheet(0, abilities = mapOf(Ability.CHARISMA to 18)))
        writeSheetRecord(database, HOME, mira, FileRecord.Resource(0, "Ки", max = 3, current = 1))
        writeSheetRecord(database, HOME, mira, FileRecord.Spell(0, "Misty Step", 2))
        val dagger = database.addItem(HOME, "Кинжал", mira)
        database.itemQueries.setPhoto(TINY_JPEG, byteArrayOf(1), null, dagger)
        database.addItem(HOME, "Чужой щит", other)
        val exporter = CampaignExporter(database)
        val graph = exporter.catalog(HOME).graph
        return MemoryFile().also { exporter.write(HOME, characterSelection(mira, graph), it) }
    }

    private fun import(
        file: MemoryFile,
        target: ImportTarget,
    ): String =
        importer
            .import(origin(file), ImportRequest(target, ConflictMode.SKIP, takeAsMine = true, takeVitals = true))
            .campaignId

    private fun assertHeroIn(campaignId: String) {
        val hero =
            database.partyMemberQueries
                .selectAll(campaignId)
                .executeAsList()
                .single()
        assertEquals("Мира", hero.name)
        assertTrue(hero.is_player_character)
        assertEquals(31L, hero.hp_current)
        val sheet = readSheetRecords(database, hero.id, 1)
        assertEquals(18, sheet.filterIsInstance<FileRecord.Sheet>().single().abilities[Ability.CHARISMA])
        assertEquals(1, sheet.filterIsInstance<FileRecord.Resource>().single { it.name == "Ки" }.current)
        assertEquals("Misty Step", sheet.filterIsInstance<FileRecord.Spell>().single().name)
        val thing =
            database.itemQueries
                .selectAll(campaignId)
                .executeAsList()
                .single()
        assertEquals("Кинжал", thing.name)
        assertEquals(hero.id, thing.owner_id)
        assertTrue(thing.worn)
        assertContentEquals(
            TINY_JPEG,
            database.itemQueries
                .selectPhoto(thing.id)
                .executeAsOne()
                .photo,
        )
    }

    @Test
    fun `a character file brings the sheet the magic the counters and the things into another campaign`() {
        assertHeroIn(import(export(), ImportTarget.Existing(OTHER)))
    }

    @Test
    fun `a new campaign made of a character file is named after the character`() {
        val made = import(export(), ImportTarget.NewCampaign("Fallback"))
        assertHeroIn(made)
        assertEquals("Мира", database.campaignQueries.selectName(made).executeAsOne())
    }

    @Test
    fun `a character file says nothing about its campaign`() {
        val file = export()
        assertFalse("Campaign $HOME" in file.text)
        assertFalse("origin-$HOME" in file.text)
        assertTrue(readImportContents(origin(file)).characterFile)
    }

    @Test
    fun `the plan takes a character whole unless the campaign has its own copy of it`() {
        val file = export()
        val planner = ImportPlanner(database)
        assertEquals(true, planner.plan(origin(file), OTHER).personal?.takenByDefault)
        assertEquals(false, planner.plan(origin(file), HOME).personal?.takenByDefault)
    }

    @Test
    fun `a namesake already in the campaign keeps its sheet by default`() {
        val file = export()
        database.addMember(OTHER, "Мира", mine = true)
        val personal = ImportPlanner(database).plan(origin(file), OTHER).personal
        assertEquals(false, personal?.ownCopy)
        assertEquals(false, personal?.takenByDefault)
    }

    @Test
    fun `a character file with the same records still offers the sheet`() {
        val plan = ImportPlanner(database).plan(origin(export()), HOME)
        assertTrue(plan.nothingNew, plan.toString())
        val view = buildCompare(plan, null, CompareAnswers())
        assertFalse(view.nothingNew)
        assertEquals(true, view.personal?.ownCopy)
    }

    private companion object {
        const val HOME = TestDatabase.FIRST_CAMPAIGN
        const val OTHER = TestDatabase.SECOND_CAMPAIGN
    }
}
