package com.lyrismet.incadent.feature.me.presentation

import app.cash.turbine.ReceiveTurbine
import com.lyrismet.incadent.core.analytics.NoOpAnalyticsTracker
import com.lyrismet.incadent.core.dice.DiceHistory
import com.lyrismet.incadent.core.dice.DiceRoll
import com.lyrismet.incadent.core.dice.d20Check
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.file.MemoryFile
import com.lyrismet.incadent.core.navigation.OverlayNavigator
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.campaign.data.CampaignRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.file.origin
import com.lyrismet.incadent.feature.campaign.presentation.route.ExportScreen
import com.lyrismet.incadent.feature.codex.data.CharacterFeatRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterResourceRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterRestRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterSheetRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterSpellRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.ItemRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.LocationRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.NpcMergeRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.NpcRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.PartyRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.QuestRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.SpeciesRepositoryImpl
import com.lyrismet.incadent.feature.codex.domain.model.Ability
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.model.Proficiency
import com.lyrismet.incadent.feature.codex.domain.model.Skill
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.domain.repository.SpellImporter
import com.lyrismet.incadent.feature.codex.presentation.party.PlayerCharacterPicker
import com.lyrismet.incadent.feature.me.presentation.spells.SpellImportDeps
import com.lyrismet.incadent.feature.session.data.SessionEntryRepositoryImpl
import com.lyrismet.incadent.feature.session.data.SessionNoteRepositoryImpl
import com.lyrismet.incadent.persistence.TestDatabase
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.russhwolf.settings.MapSettings
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.me_popover_initiative
import incadent.shared.generated.resources.me_roll_save_strength
import incadent.shared.generated.resources.sheet_skill_athletics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** the d20 thrown from the skill, saving throw and initiative of the sheet, and the file its menu offers */
@RunWith(RobolectricTestRunner::class)
class SheetRollPresenterTest {
    private val db = TestDatabase()
    private val party = PartyRepositoryImpl(db.database, db.current)
    private val sheets = CharacterSheetRepositoryImpl(db.database, db.current)
    private val preferences = AppPreferencesRepositoryImpl(MapSettings())
    private val campaigns = CampaignRepositoryImpl(db.database, db.current, preferences)
    private val history = DiceHistory()
    private val importSource = ImportSource()

    @Test
    fun `a skill throws with its bonus and again adds another throw`() =
        onSheet {
            val sink = awaitCharacter()
            sink(MeEvent.Sheet(SheetEvent.SkillTapped(Skill.ATHLETICS)))
            awaitOverlay<MeOverlay.SkillEdit> { it.bonus == 5 }
            sink(MeEvent.Overlay(OverlayEvent.Rolled))
            val first = checkNotNull(awaitOverlay<MeOverlay.SkillEdit> { it.roll != null }.roll)
            assertCheck(first, bonus = 5)
            assertEquals(Res.string.sheet_skill_athletics, first.label)

            sink(MeEvent.Overlay(OverlayEvent.Rolled))
            assertEquals(2, history.rolls.value.size)
            assertEquals(first, history.rolls.value.last())
            // a changed adjustment throws with the new bonus before it is saved
            sink(MeEvent.Overlay(OverlayEvent.NumberStepped(1)))
            sink(MeEvent.Overlay(OverlayEvent.Rolled))
            assertCheck(history.rolls.value.first(), bonus = 6)
        }

    @Test
    fun `saving the skill sheet keeps the mark set by the circle`() =
        onSheet { id ->
            val sink = awaitCharacter()
            sink(MeEvent.Sheet(SheetEvent.SkillTapped(Skill.ATHLETICS)))
            awaitOverlay<MeOverlay.SkillEdit>()
            sink(MeEvent.Overlay(OverlayEvent.NumberStepped(1)))
            sink(MeEvent.Overlay(OverlayEvent.Applied))
            awaitUntil { it.character()?.numberOf(Skill.ATHLETICS) == 6 }
            assertEquals(Proficiency.PROFICIENT, sheets.getSheet(id).skillMarks[Skill.ATHLETICS])
        }

    @Test
    fun `a saving throw opens its own sheet and throws with its bonus`() =
        onSheet {
            val sink = awaitCharacter()
            sink(MeEvent.Sheet(SheetEvent.SaveTapped(Ability.STRENGTH)))
            assertEquals(5, awaitOverlay<MeOverlay.Save>().bonus)
            sink(MeEvent.Overlay(OverlayEvent.Rolled))
            val roll = checkNotNull(awaitOverlay<MeOverlay.Save> { it.roll != null }.roll)
            assertCheck(roll, bonus = 5)
            assertEquals(Res.string.me_roll_save_strength, roll.label)
            assertEquals(listOf(roll), history.rolls.value)
            sink(MeEvent.Overlay(OverlayEvent.Closed))
            awaitUntil { it.character()?.overlay == null }
        }

    @Test
    fun `the initiative card throws and opens clean the next time`() =
        onSheet {
            val sink = awaitCharacter()
            sink(MeEvent.TileTapped(MeTile.INITIATIVE))
            sink(MeEvent.InitiativeRolled)
            val roll = checkNotNull(awaitUntil { it.character()?.initiativeRoll != null }.character()?.initiativeRoll)
            assertCheck(roll, bonus = 2)
            assertEquals(Res.string.me_popover_initiative, roll.label)
            assertEquals(listOf(roll), history.rolls.value)
            sink(MeEvent.TileTapped(MeTile.INITIATIVE))
            sink(MeEvent.TileTapped(MeTile.INITIATIVE))
            awaitUntil { it.character()?.let { me -> me.popover != null && me.initiativeRoll == null } == true }
        }

    @Test
    fun `another character does not get the throw of the one before`() =
        onSheet {
            val next = party.upsert(Aria.copy(name = "Bram", isPlayerCharacter = false))
            val sink = awaitCharacter()
            sink(MeEvent.TileTapped(MeTile.INITIATIVE))
            sink(MeEvent.InitiativeRolled)
            awaitUntil { it.character()?.initiativeRoll != null }
            sink(MeEvent.Menu(MenuAction.NOT_MINE))
            awaitUntil { it.content is MeContent.Pick }
            sink(MeEvent.Picked(next))
            awaitUntil {
                it.character()?.let { me ->
                    me.name == "Bram" &&
                        me.popover == null &&
                        me.initiativeRoll == null
                } ==
                    true
            }
        }

    @Test
    fun `an empty sheet throws a plain d20`() =
        onSheet(filled = false) {
            val sink = awaitCharacter { true }
            sink(MeEvent.Sheet(SheetEvent.SaveTapped(Ability.WISDOM)))
            assertNull(awaitOverlay<MeOverlay.Save>().bonus)
            sink(MeEvent.Overlay(OverlayEvent.Rolled))
            assertCheck(history.rolls.value.single(), bonus = 0)
        }

    @Test
    fun `an archived campaign throws nothing from the sheet`() =
        onSheet(archived = true) {
            val sink = awaitCharacter { it.readOnly && it.sheet.filled }
            sink(MeEvent.Sheet(SheetEvent.SkillTapped(Skill.ATHLETICS)))
            sink(MeEvent.Sheet(SheetEvent.SaveTapped(Ability.STRENGTH)))
            sink(MeEvent.Overlay(OverlayEvent.Rolled))
            sink(MeEvent.TileTapped(MeTile.INITIATIVE))
            sink(MeEvent.InitiativeRolled)
            assertNull(awaitUntil { it.character()?.popover != null }.character()?.overlay)
            assertTrue(history.rolls.value.isEmpty())
        }

    @Test
    fun `the menu opens the file of the character`() {
        val overlay = OverlayNavigator()
        onSheet(overlay = overlay) { id ->
            val sink = awaitCharacter()
            sink(MeEvent.Menu(MenuAction.SAVE_TO_FILE))
            assertEquals(ExportScreen(TestDatabase.FIRST_CAMPAIGN, id), overlay.top)
        }
    }

    @Test
    fun `an archived campaign still gives the file of the character away`() {
        val overlay = OverlayNavigator()
        onSheet(archived = true, overlay = overlay) { id ->
            val sink = awaitCharacter { it.readOnly && it.sheet.filled }
            sink(MeEvent.Menu(MenuAction.NOT_MINE))
            sink(MeEvent.Menu(MenuAction.SAVE_TO_FILE))
            assertEquals(ExportScreen(TestDatabase.FIRST_CAMPAIGN, id), overlay.top)
            assertTrue(checkNotNull(party.getById(id)).isPlayerCharacter)
        }
    }

    @Test
    fun `a file picked on the sheet goes to the import`() =
        onSheet {
            val sink = awaitCharacter()
            sink(MeEvent.ImportPicked(PickedFile))
            assertEquals(PickedFile, importSource.file.value)
        }

    @Test
    fun `an archived campaign takes no file in`() =
        onSheet(archived = true) {
            val sink = awaitCharacter { it.readOnly && it.sheet.filled }
            sink(MeEvent.ImportPicked(PickedFile))
            assertNull(importSource.file.value)
        }

    private fun assertCheck(
        roll: DiceRoll,
        bonus: Int,
    ) {
        assertEquals(d20Check(bonus), roll.pool)
        assertTrue(roll.values.single() in 1..20)
        assertEquals(roll.values.single() + bonus, roll.total)
    }

    private fun onSheet(
        filled: Boolean = true,
        archived: Boolean = false,
        overlay: OverlayNavigator = OverlayNavigator(),
        check: suspend ReceiveTurbine<MeState>.(Long) -> Unit,
    ) = runTest {
        val id = party.upsert(Aria)
        if (filled) {
            sheets.updateSheet(id) {
                it.copy(
                    abilities =
                        Ability.entries.associateWith { 10 } + (Ability.STRENGTH to 16) + (Ability.DEXTERITY to 14),
                    saves = setOf(Ability.STRENGTH),
                    skillMarks = mapOf(Skill.ATHLETICS to Proficiency.PROFICIENT),
                )
            }
        }
        if (archived) {
            // archiving closes the campaign, the player opens it again to read
            campaigns.archive(TestDatabase.FIRST_CAMPAIGN)
            db.current.open(TestDatabase.FIRST_CAMPAIGN)
        }
        presenter(backgroundScope).withAndroidLocals(overlay).testOnOneThread {
            check(id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun presenter(scope: CoroutineScope): MePresenter {
        val npcs = NpcRepositoryImpl(db.database, db.current)
        return MePresenter(
            sheets,
            CharacterResourceRepositoryImpl(db.database, db.current),
            CharacterSpellRepositoryImpl(db.database, db.current),
            CharacterFeatRepositoryImpl(db.database, db.current),
            ImageCompressor(),
            campaigns,
            CodexRepositories(
                party,
                npcs,
                QuestRepositoryImpl(db.database, db.current),
                LocationRepositoryImpl(db.database, db.current),
                SpeciesRepositoryImpl(db.database, db.current),
                ItemRepositoryImpl(db.database, db.current),
                NpcMergeRepositoryImpl(db.database, db.current, npcs),
            ),
            CharacterRestRepositoryImpl(db.database),
            SessionNoteRepositoryImpl(db.database, db.current),
            SessionEntryRepositoryImpl(db.database, db.current),
            UndoController(scope),
            preferences,
            SpellImportDeps(NoImport, NoOpAnalyticsTracker),
            PlayerCharacterPicker(party, preferences),
            history,
            importSource,
        )
    }
}

private val Aria =
    PartyMember(
        id = 0,
        name = "Aria",
        characterClass = "",
        race = "",
        level = 1,
        playerName = "",
        isPlayerCharacter = true,
        presence = PartyPresence.IN,
        hpMax = 30,
        hpCurrent = 25,
        description = "",
    )

private fun MeState.character(): MeCharacter? = (content as? MeContent.Character)?.character

private fun MeCharacter.numberOf(skill: Skill): Int? =
    sheet.strips
        .flatMap { it.rows }
        .first { it.skill == skill }
        .bonus

private suspend fun ReceiveTurbine<MeState>.awaitCharacter(
    // the stored sheet comes a moment after the character
    check: (MeCharacter) -> Boolean = { it.sheet.filled },
): (MeEvent) -> Unit = awaitUntil { it.character()?.let(check) == true }.eventSink

private suspend inline fun <reified T : MeOverlay> ReceiveTurbine<MeState>.awaitOverlay(
    crossinline check: (T) -> Boolean = { true },
): T {
    val state = awaitUntil { state -> (state.character()?.overlay as? T)?.let { check(it) } == true }
    return checkNotNull(state.character()?.overlay as? T)
}

private val PickedFile = origin(MemoryFile())

private object NoImport : SpellImporter {
    override suspend fun import(link: String) = error("unused")
}
