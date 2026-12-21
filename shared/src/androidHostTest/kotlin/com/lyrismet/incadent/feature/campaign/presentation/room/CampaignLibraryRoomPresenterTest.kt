package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.feature.campaign.data.remote.FakeAuthRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeSyncRepository
import com.lyrismet.incadent.feature.campaign.data.remote.TestAccount
import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import com.lyrismet.incadent.feature.campaign.presentation.CampaignLibraryEvent
import com.lyrismet.incadent.feature.campaign.presentation.CampaignLibraryPresenter
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import com.lyrismet.incadent.feature.campaign.presentation.sheet.PlayTogether
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.feature.settings.presentation.RussianOnly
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

@RunWith(RobolectricTestRunner::class)
class CampaignLibraryRoomPresenterTest {
    private val auth = FakeAuthRepository()
    private val rights = MutableStateFlow(false)
    private val rooms = FakeRoomRepository()
    private val entitlements =
        object : EntitlementRepository {
            override fun observeCanCreateRooms(): Flow<Boolean> = rights
        }

    private fun presenter() =
        CampaignLibraryPresenter(
            NoCampaigns,
            RussianOnly,
            ImportSource(),
            RoomServices(auth, entitlements, rooms, FakeSyncRepository()),
        )

    private fun join() = CampaignLibraryEvent.CampaignSheet(CampaignSheetEvent.Room(RoomEvent.JoinClicked))

    @Test
    fun `the code button of a signed out player opens the sign in sheet`() =
        runTest {
            presenter().withAndroidLocals().test {
                awaitUntil { it.library.playTogether == PlayTogether.JOIN }.eventSink(join())
                awaitUntil { it.sheet == CampaignSheetState.Room(RoomSheet.SignIn()) }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the sign in button of the first screen signs in and closes`() =
        runTest {
            presenter().withAndroidLocals().test {
                awaitUntil { it.library.signedOut }
                    .eventSink(CampaignLibraryEvent.CampaignSheet(CampaignSheetEvent.Room(RoomEvent.SignInOpened)))
                awaitUntil { it.sheet == CampaignSheetState.Room(RoomSheet.SignIn(thenJoin = false)) }
                    .eventSink(CampaignLibraryEvent.CampaignSheet(CampaignSheetEvent.Room(RoomEvent.SignInClicked)))
                awaitUntil { it.sheet == CampaignSheetState.Hidden && !it.library.signedOut }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a signed in player with the right gets both buttons and goes straight to the code`() =
        runTest {
            auth.account.value = TestAccount
            rights.value = true
            presenter().withAndroidLocals().test {
                awaitUntil { it.library.playTogether == PlayTogether.CREATE_AND_JOIN }.eventSink(join())
                awaitUntil { it.sheet == CampaignSheetState.Room(RoomSheet.Join()) }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `with the right a new campaign may go to the party and opens as an empty room`() =
        runTest {
            auth.account.value = TestAccount
            rights.value = true
            rooms.createResult = CreateRoomResult.Offline
            presenter().withAndroidLocals().test {
                val sheet = { event: CampaignSheetEvent -> CampaignLibraryEvent.CampaignSheet(event) }
                awaitUntil { it.library.playTogether == PlayTogether.CREATE_AND_JOIN }
                    .eventSink(sheet(CampaignSheetEvent.NewCampaignClicked))
                awaitUntil { (it.sheet as? CampaignSheetState.Create)?.canCreateRoom == true }
                    .eventSink(sheet(CampaignSheetEvent.TogetherSelected(true)))
                awaitUntil { (it.sheet as? CampaignSheetState.Create)?.together == true }
                    .eventSink(sheet(CampaignSheetEvent.NameChanged("Пепел")))
                awaitUntil { (it.sheet as? CampaignSheetState.Create)?.name == "Пепел" }
                    .eventSink(sheet(CampaignSheetEvent.FormNext))
                awaitUntil { (it.sheet as? CampaignSheetState.Room)?.sheet is RoomSheet.Create }
                assertEquals(listOf<Pair<String, String?>>("Пепел" to null), rooms.created)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a build without sign in hides the room buttons`() =
        runTest {
            val hidden =
                CampaignLibraryPresenter(
                    NoCampaigns,
                    RussianOnly,
                    ImportSource(),
                    RoomServices(
                        FakeAuthRepository(isAvailable = false),
                        entitlements,
                        FakeRoomRepository(),
                        FakeSyncRepository(),
                    ),
                )
            hidden.withAndroidLocals().test {
                awaitUntil { it.library.playTogether == PlayTogether.HIDDEN }
                cancelAndIgnoreRemainingEvents()
            }
        }
}
