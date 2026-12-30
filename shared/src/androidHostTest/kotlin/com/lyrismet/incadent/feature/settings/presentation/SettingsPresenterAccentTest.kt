package com.lyrismet.incadent.feature.settings.presentation

import com.lyrismet.incadent.core.appinfo.LatestVersionSource
import com.lyrismet.incadent.core.appinfo.UpdatePolicy
import com.lyrismet.incadent.core.appinfo.VersionNumber
import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.core.file.FileSink
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.core.preferences.AppearanceRepositoryImpl
import com.lyrismet.incadent.core.preferences.CloudCopy
import com.lyrismet.incadent.core.preferences.CloudCopyRepositoryImpl
import com.lyrismet.incadent.core.preferences.KEY_CLOUD_COPY_OVER_LIMIT
import com.lyrismet.incadent.core.preferences.MagicColor
import com.lyrismet.incadent.core.tutorial.TutorialController
import com.lyrismet.incadent.core.tutorial.TutorialStep
import com.lyrismet.incadent.feature.campaign.data.SpokenHere
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignTransfer
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeCatalog
import com.lyrismet.incadent.feature.campaign.domain.model.ExportEstimate
import com.lyrismet.incadent.feature.campaign.domain.model.ImportContents
import com.lyrismet.incadent.feature.campaign.domain.model.ImportPlan
import com.lyrismet.incadent.feature.campaign.domain.model.ImportRequest
import com.lyrismet.incadent.feature.campaign.domain.model.ImportResult
import com.lyrismet.incadent.feature.campaign.domain.model.RecordSelection
import com.lyrismet.incadent.feature.campaign.domain.model.TransferCandidates
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignExchangeRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.ExampleCampaignRepository
import com.lyrismet.incadent.feature.phrases.domain.repository.PhraseSnippetRepository
import com.lyrismet.incadent.feature.session.presentation.detail.FakeSessionEntryRepository
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class SettingsPresenterAccentTest {
    private val appearance = AppearanceRepositoryImpl(MapSettings())
    private val cloudCopy = CloudCopyRepositoryImpl(MapSettings(KEY_CLOUD_COPY_OVER_LIMIT to true))

    private val tutorial = TutorialController(MapSettings())
    private val example =
        object : ExampleCampaignRepository {
            var opened = 0

            override fun isOffered(): Boolean = error("unused")

            override fun decline() = error("unused")

            override suspend fun open() {
                opened++
            }
        }

    private val settings = MapSettings()

    private fun presenter(): SettingsPresenter =
        SettingsPresenter(
            languageRepository = SpokenHere(AppLanguage.RUSSIAN),
            appPreferencesRepository = AppPreferencesRepositoryImpl(settings),
            appearanceRepository = appearance,
            cloudCopyRepository = cloudCopy,
            tutorialController = tutorial,
            exampleCampaignRepository = example,
            phraseSnippetRepository = NoPhrases,
            sessionEntryRepository = FakeSessionEntryRepository(),
            campaignRepository = NoCampaigns,
            importSource = ImportSource(),
            exchangeRepository = NoExchange,
            versionName = "1.0.0",
            latestVersionSource = NoLatestVersion,
            updatePolicy = UpdatePolicy(),
        )

    @Test
    fun `starting the tutorial over opens the example and brings the hints back`() =
        runTest {
            tutorial.start(TutorialStep.LIVE_SESSION)
            tutorial.skip()
            presenter().withAndroidLocals().testOnOneThread {
                awaitItem().eventSink(SettingsEvent.TutorialReplayRequested)
                tutorial.replayRequested.first { it }
                assertEquals(1, example.opened)
                assertEquals(TutorialStep.LIVE_SESSION.chain, tutorial.pending.value.first())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the tutorial button starts over only an example that was opened`() =
        runTest {
            val preferences = AppPreferencesRepositoryImpl(settings)
            preferences.setExampleCampaignId("")
            presenter().withAndroidLocals().testOnOneThread {
                awaitUntil { it.exampleNeverOpened }
                preferences.setExampleCampaignId("example")
                awaitUntil { !it.exampleNeverOpened }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `picking a colour and applying it saves the accent`() =
        runTest {
            presenter().withAndroidLocals().testOnOneThread {
                awaitItem().eventSink(SettingsEvent.AccentOpened)
                awaitUntil { it.accentSheet == AccentColor.GOLD }.eventSink(
                    SettingsEvent.AccentPicked(AccentColor.AMETHYST),
                )
                val picked = awaitUntil { it.accentSheet == AccentColor.AMETHYST }
                assertEquals(AccentColor.GOLD, appearance.observeAccent().first())

                picked.eventSink(SettingsEvent.AccentApplied)
                awaitUntil { it.accentSheet == null && it.accent == AccentColor.AMETHYST }
                assertEquals(AccentColor.AMETHYST, appearance.observeAccent().first())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `closing the sheet without applying keeps the old accent`() =
        runTest {
            presenter().withAndroidLocals().testOnOneThread {
                awaitItem().eventSink(SettingsEvent.AccentOpened)
                awaitUntil { it.accentSheet != null }.eventSink(SettingsEvent.AccentPicked(AccentColor.TURQUOISE))
                awaitUntil { it.accentSheet == AccentColor.TURQUOISE }.eventSink(SettingsEvent.AccentDismissed)

                awaitUntil { it.accentSheet == null }
                assertEquals(AccentColor.GOLD, appearance.observeAccent().first())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `picking a magic colour and applying it saves it`() =
        runTest {
            presenter().withAndroidLocals().testOnOneThread {
                awaitItem().eventSink(SettingsEvent.MagicOpened)
                awaitUntil { it.magicSheet == MagicColor.ARCANA }.eventSink(SettingsEvent.MagicPicked(MagicColor.RUBY))
                val picked = awaitUntil { it.magicSheet == MagicColor.RUBY }
                assertEquals(MagicColor.ARCANA, appearance.observeMagicColor().first())

                picked.eventSink(SettingsEvent.MagicApplied)
                awaitUntil { it.magicSheet == null && it.magic == MagicColor.RUBY }
                assertEquals(MagicColor.RUBY, appearance.observeMagicColor().first())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `closing the magic sheet without applying keeps the old colour`() =
        runTest {
            presenter().withAndroidLocals().testOnOneThread {
                awaitItem().eventSink(SettingsEvent.MagicOpened)
                awaitUntil { it.magicSheet != null }.eventSink(SettingsEvent.MagicPicked(MagicColor.FROST))
                awaitUntil { it.magicSheet == MagicColor.FROST }.eventSink(SettingsEvent.MagicDismissed)

                awaitUntil { it.magicSheet == null }
                assertEquals(MagicColor.ARCANA, appearance.observeMagicColor().first())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `leaving the photos out of the cloud copy takes the warning away and putting them back returns it`() =
        runTest {
            presenter().withAndroidLocals().testOnOneThread {
                awaitUntil { it.cloudCopy == CloudCopy(overLimit = true, withoutPhotos = false) }
                    .eventSink(SettingsEvent.CloudCopyWithoutPhotosToggled(true))
                awaitUntil { it.cloudCopy == CloudCopy(overLimit = false, withoutPhotos = true) }
                    .eventSink(SettingsEvent.CloudCopyWithoutPhotosToggled(false))
                awaitUntil { it.cloudCopy == CloudCopy(overLimit = true, withoutPhotos = false) }
                cancelAndIgnoreRemainingEvents()
            }
        }
}

internal object NoPhrases : PhraseSnippetRepository {
    override fun observeAll(): Flow<List<String>> = flowOf(emptyList())

    override suspend fun add(text: String) = Unit

    override suspend fun remove(text: String) = Unit
}

private object NoLatestVersion : LatestVersionSource {
    override suspend fun latest(): VersionNumber? = null
}

internal object NoCampaigns : CampaignRepository {
    override fun observeAll(): Flow<List<Campaign>> = flowOf(emptyList())

    override fun observeCurrent(): Flow<Campaign?> = flowOf(null)

    override suspend fun open(id: String) = Unit

    override suspend fun create(
        name: String,
        transfer: CampaignTransfer?,
        starterPhrases: List<String>,
    ): Int = 0

    override suspend fun rename(
        id: String,
        name: String,
    ) = Unit

    override suspend fun archive(id: String) = Unit

    override suspend fun resume(id: String) = Unit

    override suspend fun deleteWithData(id: String) = Unit

    override fun observeTransferCandidates(sourceId: String): Flow<TransferCandidates> = error("unused")
}

private object NoExchange : CampaignExchangeRepository {
    override suspend fun loadCatalog(campaignId: String): ExchangeCatalog = error("unused")

    override suspend fun estimate(
        campaignId: String,
        selection: RecordSelection,
    ): ExportEstimate = error("unused")

    override suspend fun export(
        campaignId: String,
        selection: RecordSelection,
        sink: FileSink,
    ) = Unit

    override suspend fun readContents(origin: FileOrigin): ImportContents = error("unused")

    override suspend fun import(
        origin: FileOrigin,
        request: ImportRequest,
    ): ImportResult = error("unused")

    override suspend fun plan(
        origin: FileOrigin,
        campaignId: String,
    ): ImportPlan = error("unused")

    override fun observeCanUndoLastImport(campaignId: String): Flow<Boolean> = flowOf(false)

    override suspend fun undoLastImport(campaignId: String) = Unit
}
