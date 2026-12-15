package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeSyncRepository
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.withAndroidLocals
import com.slack.circuit.test.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class RoomLostPresenterTest {
    private val sync = FakeSyncRepository()
    private val rooms = FakeRoomRepository()
    private val deleted = mutableListOf<String>()
    private val campaigns =
        object : CampaignRepository by NoCampaigns {
            override fun observeCurrent(): Flow<Campaign?> =
                flowOf(Campaign("c1", "Пепел", CampaignStatus.LIVE, 0, null, null))

            override suspend fun deleteWithData(id: String) {
                deleted += id
            }
        }

    @Test
    fun `a lost room asks and keeping turns the campaign local`() =
        runTest {
            sync.status.value = RoomSync("c1", SyncStatus.Offline)
            RoomLostPresenter(campaigns, rooms, sync).withAndroidLocals().test {
                assertNull(awaitItem().campaignName)
                sync.status.value = RoomSync("c1", SyncStatus.Unavailable)
                awaitUntil { it.campaignName == "Пепел" }.eventSink(RoomLostEvent.KeepClicked)
                testScheduler.advanceUntilIdle()
                assertEquals(listOf("keep c1"), rooms.actions)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `deleting a lost campaign waits for the second answer`() =
        runTest {
            sync.status.value = RoomSync("c1", SyncStatus.Unavailable)
            RoomLostPresenter(campaigns, rooms, sync).withAndroidLocals().test {
                awaitUntil { it.campaignName == "Пепел" }.eventSink(RoomLostEvent.DeleteClicked)
                assertTrue(deleted.isEmpty())
                awaitUntil { it.confirmingDelete }.eventSink(RoomLostEvent.DeleteConfirmed)
                awaitUntil { !it.confirmingDelete }
                assertEquals(listOf("c1"), deleted)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
