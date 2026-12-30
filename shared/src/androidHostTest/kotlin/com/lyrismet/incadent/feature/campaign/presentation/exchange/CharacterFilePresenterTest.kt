package com.lyrismet.incadent.feature.campaign.presentation.exchange

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.ReceiveTurbine
import com.lyrismet.incadent.core.analytics.NoOpAnalyticsTracker
import com.lyrismet.incadent.core.file.FileStorage
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.file.MemoryFile
import com.lyrismet.incadent.core.file.exportFile
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.CampaignRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.file.CampaignExchangeRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.file.FileRecord
import com.lyrismet.incadent.feature.campaign.data.file.addItem
import com.lyrismet.incadent.feature.campaign.data.file.addMember
import com.lyrismet.incadent.feature.campaign.data.file.clearSheet
import com.lyrismet.incadent.feature.campaign.data.file.origin
import com.lyrismet.incadent.feature.campaign.data.file.readSheetRecords
import com.lyrismet.incadent.feature.campaign.data.file.writeSheetRecord
import com.lyrismet.incadent.feature.campaign.domain.exchange.characterSelection
import com.lyrismet.incadent.feature.campaign.domain.model.RecordSelection
import com.lyrismet.incadent.feature.campaign.presentation.route.ExportScreen
import com.lyrismet.incadent.feature.codex.domain.model.Ability
import com.lyrismet.incadent.persistence.TestDatabase
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.russhwolf.settings.MapSettings
import com.slack.circuit.test.FakeNavigator
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val HOME = TestDatabase.FIRST_CAMPAIGN
private const val OTHER = TestDatabase.SECOND_CAMPAIGN

/** the file of one character from its export to another campaign, through the presenters of both sheets */
@RunWith(RobolectricTestRunner::class)
class CharacterFilePresenterTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = TestDatabase().also { it.addCampaign(OTHER) }
    private val database = db.database
    private val exchange = CampaignExchangeRepositoryImpl(database, ImageCompressor())
    private val campaigns =
        CampaignRepositoryImpl(database, db.current, AppPreferencesRepositoryImpl(MapSettings()))
    private val source = ImportSource()

    private fun seedHero(): Long {
        val hero = database.addMember(HOME, "Mira", mine = true)
        database.addMember(HOME, "Torvald", mine = false)
        writeSheetRecord(database, HOME, hero, FileRecord.Sheet(0, abilities = mapOf(Ability.CHARISMA to 18)))
        database.addItem(HOME, "Dagger", hero)
        return hero
    }

    private fun exporter(screen: ExportScreen) =
        ExportPresenter(screen, exchange, FileStorage(context), FakeNavigator(screen), NoOpAnalyticsTracker)
            .withAndroidLocals()

    @Test
    fun `the export of a character has nothing to choose and is named after it`() =
        runTest {
            val screen = ExportScreen(HOME, seedHero())
            exporter(screen).testOnOneThread {
                val ready = awaitUntil { it.canGo && it.estimate != null }
                assertEquals("Mira", ready.character)
                assertEquals("Mira.incadent.json", ready.fileName)
                assertNull(ready.liveFight)

                ready.eventSink(ExportEvent.DeliverClicked(ExportDelivery.SHARE))
                assertEquals("Mira.incadent.json", awaitUntil { it.file != null }.file)
                val written = context.exportFile("Mira.incadent.json").readText()
                assertTrue("Dagger" in written)
                assertFalse("Torvald" in written)
                assertFalse("Campaign $HOME" in written)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the export of a campaign keeps its choices`() =
        runTest {
            seedHero()
            val screen = ExportScreen(HOME)
            exporter(screen).testOnOneThread {
                val ready = awaitUntil { it.canGo }
                assertNull(ready.character)
                assertTrue(ready.fileName.startsWith("Campaign"))
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a character goes to the open campaign with its sheet in one press`() =
        onImport { ready ->
            assertTrue(ready.characterFile)
            assertEquals(CharacterMatch.NEW, ready.character?.match)
            assertEquals(true, ready.character?.takeAsMine)
            import(ready)

            val hero = partyOf(OTHER).single { it.name == "Mira" }
            assertTrue(hero.is_player_character)
            assertFalse(partyOf(OTHER).single { it.name == "Bram" }.is_player_character)
            assertEquals(31L, hero.hp_current)
            assertEquals(18, charismaOf(hero.id))
            assertEquals(listOf("Dagger"), itemsOf(OTHER))
        }

    @Test
    fun `a switch turned off leaves the mark and the sheet of the campaign alone`() =
        onImport { ready ->
            ready.eventSink(ImportEvent.CharacterMineToggled(on = false))
            import(awaitUntil { it.character?.takeAsMine == false })

            assertTrue(partyOf(OTHER).single { it.name == "Bram" }.is_player_character)
            assertNull(charismaOf(partyOf(OTHER).single { it.name == "Mira" }.id))
        }

    @Test
    fun `a namesake is left alone unless the person replaces it`() =
        onImport(seed = { addNamesake() }) { ready ->
            assertEquals(CharacterMatch.NAMESAKE, ready.character?.match)
            assertEquals(false, ready.character?.replace)
            import(ready)

            assertEquals(3, partyOf(OTHER).size)
            assertEquals(8, charismaOf(partyOf(OTHER).single { it.name == "Mira" }.id))
        }

    @Test
    fun `a replaced namesake takes the sheet of the file`() =
        onImport(seed = { addNamesake() }) { ready ->
            ready.eventSink(ImportEvent.CharacterReplaceChosen(replace = true))
            import(awaitUntil { it.character?.replace == true })

            assertEquals(2, partyOf(OTHER).size)
            assertEquals(18, charismaOf(partyOf(OTHER).single { it.name == "Mira" }.id))
        }

    @Test
    fun `the same character gets back its sheet and hit points though its record is unchanged`() =
        onImport(
            campaign = HOME,
            seed = { hero ->
                clearSheet(database, hero)
                writeSheetRecord(database, HOME, hero, FileRecord.Sheet(0, abilities = mapOf(Ability.CHARISMA to 9)))
                database.partyMemberQueries.setVitals(2L, 0L, null, "", 0L, 0L, hero)
            },
        ) { ready ->
            assertEquals(CharacterMatch.SAME, ready.character?.match)
            assertEquals(true, ready.character?.ownCopy)
            import(ready)

            val hero = partyOf(HOME).single { it.name == "Mira" }
            assertEquals(31L, hero.hp_current)
            assertEquals(18, charismaOf(hero.id))
            assertEquals(listOf("Dagger"), itemsOf(HOME))
        }

    @Test
    fun `the character nobody plays now becomes the player's own again`() =
        onImport(
            campaign = HOME,
            seed = { database.partyMemberQueries.clearOtherPlayerCharacters(0L, HOME) },
        ) { ready ->
            assertEquals(CharacterMatch.SAME, ready.character?.match)
            assertEquals(true, ready.character?.takeAsMine)
            import(ready)
            assertTrue(partyOf(HOME).single { it.name == "Mira" }.is_player_character)
        }

    @Test
    fun `a friend's character does not take the mark by itself`() =
        onImport(
            campaign = HOME,
            seed = {
                database.partyMemberQueries.clearOtherPlayerCharacters(0L, HOME)
                database.addMember(HOME, "Bram", mine = true)
            },
        ) { ready ->
            assertEquals(false, ready.character?.takeAsMine)
        }

    @Test
    fun `an archived campaign takes no character in`() =
        onImport(
            seed = {
                campaigns.archive(OTHER)
                db.current.open(OTHER)
            },
            ready = { it.fileName.isNotEmpty() },
        ) { ready ->
            assertEquals(ImportDestination.NEW, ready.destination)
            assertNull(ready.character)
        }

    @Test
    fun `the file of a campaign keeps the steps of a campaign`() =
        onImport(selection = { RecordSelection(party = setOf(it)) }, title = "Campaign $HOME", ready = {
            it.currentName !=
                null
        }) { preview ->
            assertFalse(preview.characterFile)
            assertEquals(ImportDestination.NEW, preview.destination)
            preview.eventSink(ImportEvent.DestinationSelected(ImportDestination.CURRENT))
            awaitUntil { it.destination == ImportDestination.CURRENT }.eventSink(ImportEvent.PreviewNext)
            assertNull(awaitUntil { it.step == ImportStep.Items }.character)
        }

    private suspend fun ReceiveTurbine<ImportState>.import(ready: ImportState) {
        ready.eventSink(ImportEvent.PreviewNext)
        awaitUntil { it.step is ImportStep.Done }
    }

    private fun addNamesake() {
        val twin = database.addMember(OTHER, "Mira", mine = false)
        writeSheetRecord(database, OTHER, twin, FileRecord.Sheet(0, abilities = mapOf(Ability.CHARISMA to 8)))
    }

    private fun itemsOf(campaignId: String) =
        database.itemQueries
            .selectAll(campaignId)
            .executeAsList()
            .map { it.name }

    private fun partyOf(campaignId: String) = database.partyMemberQueries.selectAll(campaignId).executeAsList()

    private fun charismaOf(memberId: Long): Int? =
        readSheetRecords(database, memberId, 1)
            .filterIsInstance<FileRecord.Sheet>()
            .singleOrNull()
            ?.abilities
            ?.get(Ability.CHARISMA)

    // the file is made first, then [seed] changes the campaigns and the import opens in [campaign]
    private fun onImport(
        campaign: String = OTHER,
        seed: suspend (Long) -> Unit = {},
        ready: (ImportState) -> Boolean = { it.character != null },
        selection: suspend (Long) -> RecordSelection = {
            characterSelection(it, exchange.loadCatalog(HOME).graph)
        },
        title: String = "Mira",
        check: suspend ReceiveTurbine<ImportState>.(ImportState) -> Unit,
    ) = runTest {
        val hero = seedHero()
        database.addMember(OTHER, "Bram", mine = true)
        val file = MemoryFile()
        exchange.export(HOME, selection(hero), file)
        db.current.open(campaign)
        seed(hero)
        source.offer(origin(file))
        val presenter =
            ImportPresenter(
                exchange,
                campaigns,
                source,
                FakeNavigator(ImportScreen),
                AppPreferencesRepositoryImpl(MapSettings()),
                NoOpAnalyticsTracker,
            )
        presenter.withAndroidLocals().testOnOneThread {
            val state = awaitUntil { it.step == ImportStep.Preview && ready(it) }
            assertEquals(title, state.campaignTitle)
            check(state)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
