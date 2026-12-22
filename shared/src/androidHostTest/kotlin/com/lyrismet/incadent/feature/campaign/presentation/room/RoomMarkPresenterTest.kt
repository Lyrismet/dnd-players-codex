package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.core.navigation.OverlayNavigator
import com.lyrismet.incadent.feature.campaign.data.remote.FakeAuthRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeSyncRepository
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignRoom
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.presentation.sheet.RoomMark
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.feature.settings.presentation.NoRights
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.withAndroidLocals
import com.slack.circuit.test.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class RoomMarkPresenterTest {
    private val rooms = FakeRoomRepository()
    private val sync = FakeSyncRepository()
    private val campaigns =
        object : CampaignRepository by NoCampaigns {
            override fun observeCurrent(): Flow<Campaign?> =
                flowOf(
                    Campaign("c1", "Пепел", CampaignStatus.LIVE, 0, null, null, room = CampaignRoom("r1", false)),
                )
        }

    @Test
    fun `a screen opened later draws the whole mark before its counts are read again`() =
        runTest {
            rooms.counts.value = mapOf("c1" to 4)
            val services = RoomServices(FakeAuthRepository(), NoRights, rooms, sync)
            sync.status.value = RoomSync("c1", SyncStatus.Offline)
            RoomMarkPresenter(campaigns, services).withAndroidLocals(OverlayNavigator()).test {
                awaitUntil { it.mark != null }
                cancelAndIgnoreRemainingEvents()
            }

            val silent =
                object : RoomRepository by rooms {
                    override fun observeMemberCounts(): Flow<Map<String, Int>> = emptyFlow()
                }
            val later = RoomServices(FakeAuthRepository(), NoRights, silent, sync)
            later.lastMemberCounts = services.lastMemberCounts
            RoomMarkPresenter(campaigns, later).withAndroidLocals(OverlayNavigator()).test {
                assertEquals(RoomMark(4, SyncStatus.Offline), awaitUntil { it.mark != null }.mark)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the mark follows its room and a tap on it opens the sheet`() =
        runTest {
            rooms.counts.value = mapOf("c1" to 4)
            val services = RoomServices(FakeAuthRepository(), NoRights, rooms, sync)
            val overlay = OverlayNavigator()
            RoomMarkPresenter(campaigns, services).withAndroidLocals(overlay).test {
                awaitUntil { it.mark == RoomMark(4) }
                sync.status.value = RoomSync("c1", SyncStatus.Offline)
                awaitUntil { it.mark == RoomMark(4, SyncStatus.Offline) }.eventSink(RoomMarkEvent.Clicked)
                assertEquals(RoomScreen("c1"), overlay.top)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the copy of a deleted room has no mark`() =
        runTest {
            rooms.counts.value = mapOf("c1" to 4)
            val room = MutableStateFlow(CampaignRoom("r1", false))
            val live =
                object : CampaignRepository by NoCampaigns {
                    override fun observeCurrent(): Flow<Campaign?> =
                        room.map { Campaign("c1", "Пепел", CampaignStatus.LIVE, 0, null, null, room = it) }
                }
            val services = RoomServices(FakeAuthRepository(), NoRights, rooms, sync)
            RoomMarkPresenter(live, services).withAndroidLocals(OverlayNavigator()).test {
                awaitUntil { it.mark == RoomMark(4) }
                room.value = CampaignRoom("r1", false, goneAt = 1)
                awaitUntil { it.mark == null }
                cancelAndIgnoreRemainingEvents()
            }
        }
}
