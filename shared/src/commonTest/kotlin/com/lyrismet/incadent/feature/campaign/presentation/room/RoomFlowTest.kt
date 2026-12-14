package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.feature.campaign.data.remote.FakeAuthRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
import com.lyrismet.incadent.feature.campaign.data.remote.TestAccount
import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.JoinRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import com.lyrismet.incadent.feature.campaign.domain.model.RoomInvite
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSourceItem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomFlowTest {
    private val auth = FakeAuthRepository()
    private val rooms = FakeRoomRepository()
    private val opened = mutableListOf<String>()
    private val flow = RoomFlow(auth, rooms) { opened += it }
    private val sources = listOf(CampaignSourceItem("c1", "Тени Блэквуда", "8 сессий"))

    private fun TestScope.send(event: RoomEvent) {
        flow.onEvent(event, { sources }, this)
        runCurrent()
    }

    @Test
    fun `joining while signed out asks for the account first then shows the code`() =
        runTest {
            send(RoomEvent.JoinClicked)
            assertEquals(RoomSheet.SignIn(), flow.sheet)
            send(RoomEvent.SignInClicked)
            assertEquals(RoomSheet.Join(), flow.sheet)
        }

    @Test
    fun `a typed code is cleaned and the button waits for six characters`() =
        runTest {
            auth.account.value = TestAccount
            send(RoomEvent.JoinClicked)
            send(RoomEvent.CodeChanged("h7q-m"))
            assertEquals(RoomSheet.Join("H7QM"), flow.sheet)
            send(RoomEvent.JoinConfirmed)
            assertTrue(rooms.joined.isEmpty())
        }

    @Test
    fun `a check keeps the code and shows each answer`() =
        runTest {
            auth.account.value = TestAccount
            send(RoomEvent.JoinClicked)
            send(RoomEvent.CodeChanged("H7QM2P"))
            val pending = CompletableDeferred<JoinRoomResult>()
            rooms.pendingJoin = pending
            send(RoomEvent.JoinConfirmed)
            assertEquals(RoomSheet.Join("H7QM2P", JoinStatus.CHECKING), flow.sheet)
            // a second press and a swipe do nothing while the server is asked
            send(RoomEvent.JoinConfirmed)
            send(RoomEvent.Dismissed)
            assertEquals(1, rooms.joined.size)
            pending.complete(JoinRoomResult.Full)
            runCurrent()
            assertEquals(RoomSheet.Join("H7QM2P", JoinStatus.FULL), flow.sheet)
            rooms.pendingJoin = null
            rooms.joinResult = JoinRoomResult.NotFound
            send(RoomEvent.JoinConfirmed)
            assertEquals(RoomSheet.Join("H7QM2P", JoinStatus.NOT_FOUND), flow.sheet)
            rooms.joinResult = JoinRoomResult.Offline
            send(RoomEvent.JoinConfirmed)
            assertEquals(RoomSheet.Join("H7QM2P", JoinStatus.OFFLINE), flow.sheet)
        }

    @Test
    fun `a joined room leads to the character sheet and a saved character opens the campaign`() =
        runTest {
            auth.account.value = TestAccount
            rooms.joinResult = JoinRoomResult.Joined("room-campaign", "Морской дракон", listOf("Дима"))
            send(RoomEvent.JoinClicked)
            send(RoomEvent.CodeChanged("H7QM2P"))
            send(RoomEvent.JoinConfirmed)
            assertEquals(RoomSheet.Joined("Морской дракон", listOf("Дима"), showCharacter = true), flow.sheet)

            send(RoomEvent.ShowCharacterToggled)
            assertEquals(listOf(RoomSetting.SHOW_CHARACTER to false), rooms.settings)
            send(RoomEvent.OpenJoinedClicked)
            assertEquals(RoomSheet.Character("Морской дракон", listOf("Дима"), showCharacter = false), flow.sheet)

            send(RoomEvent.CharacterCreateClicked)
            send(RoomEvent.CharacterChanged(CharacterForm(name = "Мира", level = 3, hpMax = 21)))
            send(RoomEvent.CharacterSaved)
            assertNull(flow.sheet)
            assertEquals(listOf("room-campaign" to MyCharacter("Мира", "", "", 3, 21)), rooms.characters)
            assertEquals(listOf("room-campaign"), opened)
        }

    @Test
    fun `later opens the campaign without a character`() =
        runTest {
            auth.account.value = TestAccount
            rooms.joinResult = JoinRoomResult.Joined("room-campaign", "Морской дракон", emptyList())
            send(RoomEvent.JoinClicked)
            send(RoomEvent.CodeChanged("H7QM2P"))
            send(RoomEvent.JoinConfirmed)
            send(RoomEvent.OpenJoinedClicked)
            send(RoomEvent.CharacterLater)
            assertNull(flow.sheet)
            assertTrue(rooms.characters.isEmpty())
            assertEquals(listOf("room-campaign"), opened)
        }

    @Test
    fun `a room from a campaign takes its name and shows the code once made`() =
        runTest {
            rooms.createResult = CreateRoomResult.Created("copy", "Тени Блэквуда", RoomInvite("H7QM2P", Long.MAX_VALUE))
            send(RoomEvent.CreateClicked)
            send(RoomEvent.CreateModeSelected(fromCampaign = true))
            val picking = flow.sheet
            assertIs<RoomSheet.Create>(picking)
            assertTrue(!picking.canCreate)
            send(RoomEvent.CreateSourceSelected("c1"))
            assertEquals("Тени Блэквуда", (flow.sheet as RoomSheet.Create).name)
            send(RoomEvent.CreateConfirmed)
            assertEquals(listOf<Pair<String, String?>>("Тени Блэквуда" to "c1"), rooms.created)
            val made = flow.sheet
            assertIs<RoomSheet.Created>(made)
            assertEquals("H7QM2P", made.code)
            send(RoomEvent.OpenCreatedClicked)
            assertEquals(listOf("copy"), opened)
        }

    @Test
    fun `an empty room leaves no source and a failed one keeps the form with the reason`() =
        runTest {
            rooms.createResult = CreateRoomResult.Offline
            send(RoomEvent.CreateClicked)
            send(RoomEvent.CreateSourceSelected("c1"))
            send(RoomEvent.CreateModeSelected(fromCampaign = false))
            send(RoomEvent.CreateNameChanged("Пепел"))
            send(RoomEvent.CreateConfirmed)
            assertEquals(listOf<Pair<String, String?>>("Пепел" to null), rooms.created)
            assertEquals(CreateError.OFFLINE, (flow.sheet as RoomSheet.Create).error)
        }
}
