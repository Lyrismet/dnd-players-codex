package com.lyrismet.incadent.feature.campaign.data

import com.lyrismet.incadent.core.file.MemoryFile
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.core.preferences.LanguageRepository
import com.lyrismet.incadent.feature.campaign.data.file.CampaignExchangeRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.file.origin
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.RecordSelection
import com.lyrismet.incadent.feature.mention.domain.mentionRefsIn
import com.lyrismet.incadent.persistence.TestDatabase
import com.lyrismet.incadent.stringFolder
import com.russhwolf.settings.MapSettings
import incadent.shared.generated.resources.Res
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** the example campaign from the files of the app: what opening it puts in and how it is left and come back to */
@RunWith(RobolectricTestRunner::class)
class ExampleCampaignTest {
    private val db = TestDatabase()
    private val database = db.database
    private val settings = MapSettings()
    private val preferences = AppPreferencesRepositoryImpl(settings)
    private val campaigns = CampaignRepositoryImpl(database, db.current, preferences)
    private val exchange = CampaignExchangeRepositoryImpl(database, ImageCompressor())

    private fun examples() =
        ExampleCampaignRepositoryImpl(campaigns, exchange, preferences, SpokenHere(AppLanguage.RUSSIAN))

    // a new device, the test database starts with a campaign
    private suspend fun withoutCampaigns() {
        campaigns.deleteWithData(TestDatabase.FIRST_CAMPAIGN)
        settings.clear()
    }

    private suspend fun example() = campaigns.observeAll().first().single { it.isExample }

    @Test
    fun `the example opens in every language with all its records`() =
        runTest {
            AppLanguage.entries.forEach { language ->
                val db = TestDatabase()
                val preferences = AppPreferencesRepositoryImpl(MapSettings())
                val campaigns = CampaignRepositoryImpl(db.database, db.current, preferences)
                val exchange = CampaignExchangeRepositoryImpl(db.database, ImageCompressor())
                campaigns.deleteWithData(TestDatabase.FIRST_CAMPAIGN)
                val examples =
                    ExampleCampaignRepositoryImpl(campaigns, exchange, preferences, SpokenHere(language))
                examples.open()

                val example = checkNotNull(campaigns.observeCurrent().first())
                assertTrue(example.isLiveExample, language.tag)
                assertEquals("Aria".takeIf { language != AppLanguage.RUSSIAN } ?: "Ария", example.player?.name)
                assertTrue(example.name.startsWith(EXAMPLE_WORD.getValue(language)), example.name)

                val catalog = exchange.loadCatalog(example.id)
                assertEquals(3, catalog.options.sessionCount)
                assertEquals(19, catalog.options.recordCount)
                // the live session is the last one and has the mention the hint points at
                val sessions =
                    db.database.sessionNoteQueries
                        .selectAll(example.id)
                        .executeAsList()
                assertEquals(listOf(true, false, false), sessions.map { it.ended_at == null })
                val live =
                    db.database.sessionEntryQueries
                        .selectForSession(sessions.first().id)
                        .executeAsList()
                assertTrue(mentionRefsIn(live.last().body).isNotEmpty())
                assertEquals(
                    1,
                    db.database.combatQueries
                        .selectAll(example.id)
                        .executeAsList()
                        .size,
                )
            }
        }

    @Test
    fun `the first note speaks to the player and names the button by its label`() =
        runTest {
            AppLanguage.entries.forEach { language ->
                val lines = Res.readBytes("files/example-${language.tag}.incadent.json").decodeToString().lines()
                val note = lines.first { "\"t\":\"entry\"" in it }
                assertContains(note, label(language, "example_create_own"))
                assertContains(note, label(language, "example_row_title"))
            }
        }

    @Test
    fun `the schools of the spells are words of the language and not codes`() =
        runTest {
            AppLanguage.entries.forEach { language ->
                val file = Res.readBytes("files/example-${language.tag}.incadent.json").decodeToString()
                assertContains(file, "\"school\":\"${label(language, "me_spells_school_divination")}\"")
                assertContains(file, "\"school\":\"${label(language, "me_spells_school_evocation")}\"")
            }
        }

    @Test
    fun `an exported example is a file the app takes back`() =
        runTest {
            withoutCampaigns()
            examples().open()
            val file = MemoryFile()
            exchange.export(example().id, RecordSelection(sessions = setOf()), file)
            assertEquals(example().name, exchange.readContents(origin(file)).campaignName)
        }

    @Test
    fun `the example is offered until it is opened and not again once it is deleted`() =
        runTest {
            withoutCampaigns()
            assertTrue(examples().isOffered())
            assertEquals(emptyList(), campaigns.observeAll().first())
            examples().open()
            assertFalse(examples().isOffered())
            campaigns.deleteWithData(example().id)
            assertFalse(examples().isOffered())
        }

    @Test
    fun `a player who deletes or finishes the last campaign is not offered the example`() =
        runTest {
            campaigns.archive(TestDatabase.FIRST_CAMPAIGN)
            assertFalse(examples().isOffered())
            settings.clear()
            campaigns.deleteWithData(TestDatabase.FIRST_CAMPAIGN)
            assertFalse(examples().isOffered())
        }

    @Test
    fun `a declined example is not offered again and still opens on request`() =
        runTest {
            withoutCampaigns()
            examples().decline()
            assertFalse(examples().isOffered())
            assertEquals(emptyList(), campaigns.observeAll().first())
            examples().open()
            assertTrue(checkNotNull(campaigns.observeCurrent().first()).isLiveExample)
        }

    @Test
    fun `the last game of the example is played no earlier than yesterday`() =
        runTest {
            val today = LocalDate.now()
            withoutCampaigns()
            examples().open()
            val last = checkNotNull(example().lastSessionDate)
            assertTrue(last.date.toString() >= today.minusDays(1).toString())
            assertTrue(last.date.toString() <= LocalDate.now().toString())
        }

    @Test
    fun `a campaign of one's own sends the example to the archive`() =
        runTest {
            withoutCampaigns()
            examples().open()
            campaigns.create("Mine")

            assertEquals(CampaignStatus.ARCHIVED, example().status)
            val open = checkNotNull(campaigns.observeCurrent().first())
            assertEquals("Mine", open.name)
            assertEquals(CampaignStatus.LIVE, open.status)
        }

    @Test
    fun `reopening takes the example out of the archive with what was written in it`() =
        runTest {
            withoutCampaigns()
            examples().open()
            val before = example()
            campaigns.create("Mine")
            examples().open()

            assertEquals(before.id, example().id)
            assertTrue(checkNotNull(campaigns.observeCurrent().first()).isLiveExample)
        }

    @Test
    fun `reopening a deleted example puts it in anew`() =
        runTest {
            withoutCampaigns()
            examples().open()
            val before = example().id
            campaigns.create("Mine")
            campaigns.deleteWithData(before)
            examples().open()

            assertNotEquals(before, example().id)
            assertTrue(checkNotNull(campaigns.observeCurrent().first()).isLiveExample)
            assertEquals(2, campaigns.observeAll().first().size)
        }

    private fun label(
        language: AppLanguage,
        key: String,
    ): String {
        val xml = java.io.File("src/commonMain/composeResources/${stringFolder(language)}/strings.xml").readText()
        return xml.substringAfter("<string name=\"$key\">").substringBefore("</string>")
    }
}

private val EXAMPLE_WORD =
    mapOf(
        AppLanguage.RUSSIAN to "Пример",
        AppLanguage.ENGLISH to "Example",
        AppLanguage.SPANISH to "Ejemplo",
        AppLanguage.PORTUGUESE to "Exemplo",
        AppLanguage.GERMAN to "Beispiel",
        AppLanguage.POLISH to "Przykład",
    )

// the real repository asks the device for its language, a host test has no device
internal class SpokenHere(
    private val language: AppLanguage,
) : LanguageRepository {
    override fun observeLanguage(): Flow<AppLanguage> = flowOf(language)

    override fun setLanguage(language: AppLanguage) = Unit
}
