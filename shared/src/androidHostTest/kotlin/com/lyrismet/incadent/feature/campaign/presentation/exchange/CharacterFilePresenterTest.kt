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
import com.lyrismet.incadent.feature.campaign.data.file.origin
import com.lyrismet.incadent.feature.campaign.data.file.readSheetRecords
import com.lyrismet.incadent.feature.campaign.data.file.writeSheetRecord
import com.lyrismet.incadent.feature.campaign.domain.exchange.characterSelection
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
    fun `a character added to the open campaign comes with the sheet without touching a switch`() =
        onComparison {
            val compare = awaitUntil { it.compare != null }
            assertEquals(true, compare.compare?.personal?.takeAsMine)
            assertEquals(true, compare.compare?.personal?.takeVitals)
            compare.eventSink(ImportEvent.ImportConfirmed)
            awaitUntil { it.step is ImportStep.Done }

            val hero = partyOf(OTHER).single { it.name == "Mira" }
            assertTrue(hero.is_player_character)
            assertFalse(partyOf(OTHER).single { it.name == "Bram" }.is_player_character)
            assertEquals(31L, hero.hp_current)
            assertEquals(18, abilitiesOf(hero.id)?.get(Ability.CHARISMA))
        }

    @Test
    fun `a switch turned off leaves the mark and the sheet of the campaign alone`() =
        onComparison {
            val compare = awaitUntil { it.compare != null }
            compare.eventSink(ImportEvent.TakeAsMineToggled(on = false))
            val off = awaitUntil { it.compare?.personal?.takeAsMine == false }
            off.eventSink(ImportEvent.ImportConfirmed)
            awaitUntil { it.step is ImportStep.Done }

            assertTrue(partyOf(OTHER).single { it.name == "Bram" }.is_player_character)
            assertNull(abilitiesOf(partyOf(OTHER).single { it.name == "Mira" }.id))
        }

    private fun partyOf(campaignId: String) = database.partyMemberQueries.selectAll(campaignId).executeAsList()

    private fun abilitiesOf(memberId: Long): Map<Ability, Int>? =
        readSheetRecords(database, memberId, 1).filterIsInstance<FileRecord.Sheet>().singleOrNull()?.abilities

    // the other campaign is open with a character of its own, the file is on the comparison step
    private fun onComparison(check: suspend ReceiveTurbine<ImportState>.() -> Unit) =
        runTest {
            val hero = seedHero()
            database.addMember(OTHER, "Bram", mine = true)
            val file = MemoryFile()
            exchange.export(HOME, characterSelection(hero, exchange.loadCatalog(HOME).graph), file)
            db.current.open(OTHER)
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
                val preview = awaitUntil { it.step == ImportStep.Preview && it.currentName != null }
                assertTrue(preview.characterFile)
                assertEquals("Mira", preview.campaignTitle)
                preview.eventSink(ImportEvent.DestinationSelected(ImportDestination.CURRENT))
                awaitUntil { it.destination == ImportDestination.CURRENT }.eventSink(ImportEvent.PreviewNext)
                awaitUntil { it.step == ImportStep.Items }.eventSink(ImportEvent.ItemsNext)
                check()
                cancelAndIgnoreRemainingEvents()
            }
        }
}
