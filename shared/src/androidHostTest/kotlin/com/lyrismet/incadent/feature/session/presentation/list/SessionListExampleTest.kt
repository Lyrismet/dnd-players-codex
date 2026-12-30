package com.lyrismet.incadent.feature.session.presentation.list

import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.CampaignRepositoryImpl
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import com.lyrismet.incadent.persistence.TestDatabase
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val EXAMPLE = TestDatabase.FIRST_CAMPAIGN

// the row over the sessions of the example and what its button does
@RunWith(RobolectricTestRunner::class)
class SessionListExampleTest {
    private val db = TestDatabase()
    private val preferences = AppPreferencesRepositoryImpl(MapSettings())
    private val campaigns = CampaignRepositoryImpl(db.database, db.current, preferences)

    private fun presenter(scope: CoroutineScope) =
        sessionListPresenter(db, scope, preferences = preferences, campaigns = campaigns)

    @Test
    fun `creating a campaign of one's own opens it and archives the example`() =
        runTest {
            preferences.setExampleCampaignId(EXAMPLE)
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                val sink = awaitUntil { it.exampleOpen }.eventSink
                sink(SessionListEvent.CampaignSheet(CampaignSheetEvent.NewCampaignClicked))
                awaitUntil { it.campaignSheet is CampaignSheetState.Create }
                sink(SessionListEvent.CampaignSheet(CampaignSheetEvent.NameChanged("Mine")))
                awaitUntil { (it.campaignSheet as? CampaignSheetState.Create)?.canProceed == true }
                sink(SessionListEvent.CampaignSheet(CampaignSheetEvent.FormNext))

                assertFalse(awaitUntil { it.campaignName == "Mine" }.exampleOpen)
                sink(SessionListEvent.CampaignSheet(CampaignSheetEvent.LibraryOpened))
                val sheet = awaitUntil { (it.campaignSheet as? CampaignSheetState.Library) != null }.campaignSheet
                val library = (sheet as CampaignSheetState.Library).library
                assertTrue(library.archived.single().id == EXAMPLE)
                assertTrue(library.live.single().name == "Mine")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the example is deleted by its name typed without the dot`() =
        runTest {
            preferences.setExampleCampaignId(EXAMPLE)
            campaigns.rename(EXAMPLE, "Example · Ford")
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                val sink = awaitUntil { it.campaignName == "Example · Ford" }.eventSink
                sink(SessionListEvent.CampaignSheet(CampaignSheetEvent.DeleteDataClicked))
                awaitUntil { it.campaignSheet is CampaignSheetState.DeleteData }
                sink(SessionListEvent.CampaignSheet(CampaignSheetEvent.DeleteTypedChanged("Example Ford")))
                awaitUntil { (it.campaignSheet as? CampaignSheetState.DeleteData)?.canDelete == true }
                sink(SessionListEvent.CampaignSheet(CampaignSheetEvent.DeleteConfirmed))
                campaigns.observeAll().first { it.isEmpty() }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a campaign of one's own has no example row`() =
        runTest {
            preferences.setExampleCampaignId("")
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                assertFalse(awaitUntil { it.campaignId == EXAMPLE }.exampleOpen)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
