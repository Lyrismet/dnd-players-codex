package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.core.navigation.OverlayNavigator
import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeSyncRepository
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.RoomActionResult
import com.lyrismet.incadent.feature.campaign.domain.model.RoomDetails
import com.lyrismet.incadent.feature.campaign.domain.model.RoomInvite
import com.lyrismet.incadent.feature.campaign.domain.model.RoomParticipant
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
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
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru")
class RoomPresenterTest {
    private val rooms = FakeRoomRepository()
    private val sync = FakeSyncRepository()
    private val deleted = mutableListOf<String>()
    private val campaigns =
        object : CampaignRepository by NoCampaigns {
            override fun observeAll(): Flow<List<Campaign>> =
                flowOf(listOf(Campaign("c1", "Пепел", CampaignStatus.LIVE, 0, null, null)))

            override suspend fun deleteWithData(id: String) {
                deleted += id
            }
        }
    private val screen = RoomScreen("c1")
    private val navigator = FakeNavigator(screen)

    private fun room(
        isOwner: Boolean = true,
        others: Int = 1,
    ) = RoomDetails(
        isOwner = isOwner,
        invite = RoomInvite("H7QM2P", Long.MAX_VALUE),
        members =
            listOf(RoomParticipant("me", "Аня", isOwner = isOwner, isMe = true, characterKey = "mira")) +
                (1..others).map {
                    RoomParticipant("u$it", "Лена $it", characterKey = "sel", showCharacter = false)
                },
    )

    private fun presenter() =
        RoomPresenter(
            screen,
            rooms,
            campaigns,
            FakePartyRepository(member(1, "Мира", "mira"), member(2, "Сэлвин", "sel")),
            sync,
            navigator,
        ).withAndroidLocals()

    private fun member(
        id: Long,
        name: String,
        key: String,
    ) = PartyMember(id, name, "Колдунья", "Тифлинг", 7, "", false, PartyPresence.IN, 40, 40, "", originId = key)

    @Test
    fun `the owner sees the code and a hidden character stays without a sheet line`() =
        runTest {
            rooms.room.value = room()
            presenter().test {
                val view =
                    awaitUntil {
                        it.room
                            ?.members
                            ?.first()
                            ?.character != null
                    }.room
                assertTrue(view?.invite is InviteView.Code)
                assertEquals(listOf("Мира · тифлинг, колдунья 7 ур.", null), view?.members?.map { it.character })
                assertEquals(listOf(false, true), view?.members?.map { it.hidden })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a player sees no code and a full room shows none to the owner`() =
        runTest {
            rooms.room.value = room(isOwner = false)
            presenter().test {
                assertNull(awaitUntil { it.room != null }.room?.invite)
                rooms.room.value = room(others = 7)
                awaitUntil { it.room?.invite == InviteView.Full }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `excluding a member asks first`() =
        runTest {
            rooms.room.value = room()
            presenter().test {
                awaitUntil { it.room != null }.eventSink(RoomSheetEvent.ExcludeClicked("u1"))
                val asked = awaitUntil { it.dialog is RoomDialog.Exclude }
                assertTrue(rooms.actions.isEmpty())
                asked.eventSink(RoomSheetEvent.Confirmed)
                awaitUntil { !it.busy && it.dialog == null }
                assertEquals(listOf("exclude u1"), rooms.actions)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the room is deleted only after its name is typed`() =
        runTest {
            rooms.room.value = room()
            presenter().test {
                awaitUntil { it.room != null && it.campaignName == "Пепел" }
                    .eventSink(RoomSheetEvent.DeleteClicked)
                val empty = awaitUntil { it.dialog != null }
                empty.eventSink(RoomSheetEvent.Confirmed)
                assertTrue(rooms.actions.isEmpty())
                empty.eventSink(RoomSheetEvent.TypedChanged("Пепел"))
                awaitUntil { it.canDelete }.eventSink(RoomSheetEvent.Confirmed)
                navigator.awaitPop()
                assertEquals(listOf("delete"), rooms.actions)
                assertTrue(deleted.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the leave dialog offers the character file and comes back to the same dialog`() =
        runTest {
            rooms.room.value = room(isOwner = false)
            val overlay = OverlayNavigator()
            RoomPresenter(
                screen,
                rooms,
                campaigns,
                FakePartyRepository(member(1, "Мира", "mira").copy(isPlayerCharacter = true)),
                sync,
                navigator,
            ).withAndroidLocals(overlay).test {
                awaitUntil { it.myCharacter == "Мира" }.eventSink(RoomSheetEvent.LeaveClicked)
                awaitUntil { it.dialog == RoomDialog.Leave }.eventSink(RoomSheetEvent.LeaveExportClicked)
                navigator.awaitPop()
                assertEquals(ExportScreen("c1", 1), overlay.top)
                overlay.pop()
                assertEquals(RoomScreen("c1", leaving = true), overlay.top)
                assertTrue(deleted.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `leaving removes the campaign once the server let go`() =
        runTest {
            rooms.room.value = room(isOwner = false)
            presenter().test {
                awaitUntil { it.room != null }.eventSink(RoomSheetEvent.LeaveClicked)
                awaitUntil { it.dialog == RoomDialog.Leave }.eventSink(RoomSheetEvent.Confirmed)
                navigator.awaitPop()
                assertEquals(listOf("c1"), deleted)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `leaving without a connection keeps the campaign`() =
        runTest {
            rooms.room.value = room(isOwner = false)
            rooms.actionResult = RoomActionResult.OFFLINE
            presenter().test {
                awaitUntil { it.room != null }.eventSink(RoomSheetEvent.LeaveClicked)
                awaitUntil { it.dialog == RoomDialog.Leave }.eventSink(RoomSheetEvent.Confirmed)
                awaitUntil { it.error == RoomActionResult.OFFLINE }
                assertTrue(deleted.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the members carry who is me who owns and who left`() =
        runTest {
            val inside = room()
            val gone = RoomParticipant("gone", "Оля", left = true)
            rooms.room.value = inside.copy(members = inside.members + gone)
            presenter().test {
                val view = awaitUntil { it.room != null }.room
                assertEquals(listOf(true, false, false), view?.members?.map { it.isMe })
                assertEquals(listOf(true, false, false), view?.members?.map { it.isOwner })
                assertEquals(listOf(false, false, true), view?.members?.map { it.left })
                assertEquals(2, view?.memberCount)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `my switches show what the room holds`() =
        runTest {
            val me = RoomParticipant("me", "Аня", isMe = true, allowEdits = false, signByCharacter = true)
            rooms.room.value = room().copy(members = listOf(me))
            presenter().test {
                val settings = awaitUntil { it.room?.settings != null }.room?.settings
                assertEquals(MyRoomSettings(true, false, true, "Аня", null), settings)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `an expired code is not offered and a new one can be asked for`() =
        runTest {
            rooms.room.value = room().copy(invite = RoomInvite("H7QM2P", 0))
            presenter().test {
                val expired = awaitUntil { it.room != null }
                assertEquals(InviteView.Expired("H7QM2P"), expired.room?.invite)
                expired.eventSink(RoomSheetEvent.NewCodeClicked)
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(listOf("reset"), rooms.actions)
        }

    @Test
    fun `a live code is reset only after the confirmation`() =
        runTest {
            rooms.room.value = room()
            presenter().test {
                awaitUntil { it.room != null }.eventSink(RoomSheetEvent.ResetClicked)
                val asked = awaitUntil { it.dialog is RoomDialog.ResetCode }
                assertTrue(rooms.actions.isEmpty())
                asked.eventSink(RoomSheetEvent.Confirmed)
                awaitUntil { !it.busy && it.dialog == null }
                assertEquals(listOf("reset"), rooms.actions)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a switch is written at once`() =
        runTest {
            rooms.room.value = room()
            presenter().test {
                awaitUntil { it.room != null }
                    .eventSink(RoomSheetEvent.SettingChanged(RoomSetting.ALLOW_EDITS, false))
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(listOf(RoomSetting.ALLOW_EDITS to false), rooms.settings)
        }

    @Test
    fun `the sheet shows the status of its own room and retries a failed send`() =
        runTest {
            sync.status.value = RoomSync("other", SyncStatus.Offline)
            presenter().test {
                assertNull(awaitUntil { it.campaignName.isNotEmpty() }.sync)
                sync.status.value = RoomSync("c1", SyncStatus.Failed(refused = true))
                awaitUntil { it.sync == SyncStatus.Failed(refused = true) }.eventSink(RoomSheetEvent.RetryClicked)
                assertEquals(1, sync.retries)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
