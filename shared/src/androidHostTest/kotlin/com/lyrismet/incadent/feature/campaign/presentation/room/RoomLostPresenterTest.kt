package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.core.navigation.OverlayNavigator
import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeSyncRepository
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignRoom
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.exchange.ExportScreen
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.presentation.summary.FakePartyRepository
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.withAndroidLocals
import com.slack.circuit.test.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class RoomLostPresenterTest {
    private val sync = FakeSyncRepository()
    private val rooms = FakeRoomRepository()
    private val overlay = OverlayNavigator()
    private val deleted = mutableListOf<String>()
    private val current =
        MutableStateFlow<Campaign?>(
            Campaign("c1", "Пепел", CampaignStatus.LIVE, 0, null, null, CampaignRoom("r1", false)),
        )
    private val campaigns =
        object : CampaignRepository by NoCampaigns {
            override fun observeCurrent(): Flow<Campaign?> = current

            override suspend fun deleteWithData(id: String) {
                deleted += id
            }
        }
    private val party =
        FakePartyRepository(
            PartyMember(7, "Мира", "Колдун", "Тифлинг", 7, "", true, PartyPresence.IN, 40, 40, ""),
        )

    private fun presenter() = RoomLostPresenter(campaigns, rooms, sync, party).withAndroidLocals(overlay)

    @Test
    fun `an excluded member saves the character to a file first`() =
        runTest {
            sync.status.value = RoomSync("c1", SyncStatus.Offline)
            presenter().test {
                assertNull(awaitItem().lost)
                sync.status.value = RoomSync("c1", SyncStatus.Unavailable)
                val lost = awaitUntil { it.lost != null }
                assertEquals(LostRoom.Excluded("Пепел", LostCharacter(7, "Мира")), lost.lost)
                lost.eventSink(RoomLostEvent.SaveCharacterClicked)
                assertEquals(ExportScreen("c1", 7), overlay.top)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `closing without saving asks again before the campaign goes`() =
        runTest {
            sync.status.value = RoomSync("c1", SyncStatus.Unavailable)
            presenter().test {
                awaitUntil { it.lost != null }.eventSink(RoomLostEvent.CloseClicked)
                assertTrue(deleted.isEmpty())
                awaitUntil { it.confirmingClose }.eventSink(RoomLostEvent.CloseCancelled)
                awaitUntil { !it.confirmingClose }.eventSink(RoomLostEvent.CloseClicked)
                awaitUntil { it.confirmingClose }.eventSink(RoomLostEvent.CloseConfirmed)
                awaitUntil { !it.confirmingClose }
                testScheduler.advanceUntilIdle()
                assertEquals(listOf("c1"), deleted)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `keeping an excluded campaign turns it local`() =
        runTest {
            sync.status.value = RoomSync("c1", SyncStatus.Unavailable)
            presenter().test {
                awaitUntil { it.lost != null }.eventSink(RoomLostEvent.KeepClicked)
                testScheduler.advanceUntilIdle()
                assertEquals(listOf("keep c1"), rooms.actions)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a deleted room offers the export and keeps a read-only copy`() =
        runTest {
            current.value = current.value?.copy(room = CampaignRoom("r1", false, goneAt = 1))
            sync.status.value = RoomSync("c1", SyncStatus.Unavailable)
            presenter().test {
                val lost = awaitUntil { it.lost != null }
                assertIs<LostRoom.Deleted>(lost.lost)
                lost.eventSink(RoomLostEvent.ExportCampaignClicked)
                testScheduler.advanceUntilIdle()
                assertEquals(listOf("copy c1"), rooms.actions)
                assertEquals(ExportScreen("c1"), overlay.top)
                current.value = current.value?.copy(status = CampaignStatus.ARCHIVED)
                awaitUntil { it.lost == null }
                cancelAndIgnoreRemainingEvents()
            }
        }
}
