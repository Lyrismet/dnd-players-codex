package com.lyrismet.incadent.feature.settings.presentation

import com.lyrismet.incadent.feature.campaign.data.remote.EntitlementRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.remote.FakeAuthRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeEntitlementSource
import com.lyrismet.incadent.feature.campaign.data.remote.FakeSyncRepository
import com.lyrismet.incadent.feature.campaign.data.remote.SYNC_FLAG
import com.lyrismet.incadent.feature.campaign.data.remote.TestAccount
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignPlayer
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignRoom
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountEvent
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountSheet
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountState
import com.lyrismet.incadent.feature.campaign.presentation.account.CharacterFile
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

@RunWith(RobolectricTestRunner::class)
class SettingsPresenterAccountTest {
    private val auth = FakeAuthRepository()
    private val source = FakeEntitlementSource()

    private val sync = FakeSyncRepository()

    private fun presenter(
        fakeAuth: FakeAuthRepository = auth,
        campaigns: CampaignRepository = NoCampaigns,
    ) = settingsPresenter(
        auth = fakeAuth,
        entitlements = EntitlementRepositoryImpl(fakeAuth, source),
        sync = sync,
        campaigns = campaigns,
    )

    @Test
    fun `without sign in on the platform the group is hidden`() =
        runTest {
            presenter(FakeAuthRepository(isAvailable = false)).withAndroidLocals().test {
                assertEquals(AccountState.Hidden, awaitItem().account)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `signing in from the row shows the account with its right`() =
        runTest {
            source.flags.value = mapOf(TestAccount.uid to setOf(SYNC_FLAG))
            presenter().withAndroidLocals().test {
                awaitUntil { it.account == AccountState.SignedOut }.eventSink(
                    SettingsEvent.Account(AccountEvent.Opened),
                )
                awaitUntil { it.accountSheet == AccountSheet.SignIn() }
                    .eventSink(SettingsEvent.Account(AccountEvent.SignInClicked))
                awaitUntil { it.accountSheet == null && it.account == AccountState.SignedIn(TestAccount, true) }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a failed sign in keeps the sheet open with the error`() =
        runTest {
            auth.nextResult = SignInResult.Failed
            presenter().withAndroidLocals().test {
                awaitItem().eventSink(SettingsEvent.Account(AccountEvent.Opened))
                awaitUntil { it.accountSheet != null }.eventSink(SettingsEvent.Account(AccountEvent.SignInClicked))
                awaitUntil { it.accountSheet == AccountSheet.SignIn(failed = true) }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `signing out from the account sheet brings the sign in row back`() =
        runTest {
            auth.account.value = TestAccount
            presenter().withAndroidLocals().test {
                awaitUntil { it.account is AccountState.SignedIn }.eventSink(SettingsEvent.Account(AccountEvent.Opened))
                awaitUntil { it.accountSheet == AccountSheet.Details }
                    .eventSink(SettingsEvent.Account(AccountEvent.SignOutClicked))
                awaitUntil { it.accountSheet == AccountSheet.SignOut }
                    .eventSink(SettingsEvent.Account(AccountEvent.SignOutConfirmed))
                awaitUntil { it.accountSheet == null && it.account == AccountState.SignedOut }
                assertEquals(1, auth.signOuts)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the sign out question counts the unsent changes and waiting keeps the account`() =
        runTest {
            auth.account.value = TestAccount
            sync.unsent.value = 3
            presenter().withAndroidLocals().test {
                awaitUntil { it.account is AccountState.SignedIn }
                    .eventSink(SettingsEvent.Account(AccountEvent.SignOutClicked))
                awaitUntil { it.accountSheet == AccountSheet.SignOut && it.signOut.unsent == 3 }
                    .eventSink(SettingsEvent.Account(AccountEvent.Dismissed))
                awaitUntil { it.accountSheet == null }
                assertEquals(0, auth.signOuts)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the export of the sign out question takes the open room and else the first one`() =
        runTest {
            auth.account.value = TestAccount
            val first = room("first", memberId = 1)
            val open = room("open", memberId = 7)
            val own = room("own", memberId = 9).copy(room = null)
            val outside = campaigns(listOf(first, open, own), current = own)
            presenter(campaigns = outside).withAndroidLocals().test {
                assertEquals(CharacterFile("first", 1), awaitUntil { it.signOut.export != null }.signOut.export)
                cancelAndIgnoreRemainingEvents()
            }
            presenter(campaigns = campaigns(listOf(first, open, own), current = open)).withAndroidLocals().test {
                assertEquals(CharacterFile("open", 7), awaitUntil { it.signOut.export != null }.signOut.export)
                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun room(
        id: String,
        memberId: Long,
    ) = Campaign(
        id = id,
        name = id,
        status = CampaignStatus.LIVE,
        sessionCount = 0,
        lastSessionDate = null,
        player = CampaignPlayer("Aria", "", null, memberId),
        room = CampaignRoom(roomId = "r-$id", isOwner = false),
    )

    private fun campaigns(
        all: List<Campaign>,
        current: Campaign,
    ): CampaignRepository =
        object : CampaignRepository by NoCampaigns {
            override fun observeAll(): Flow<List<Campaign>> = flowOf(all)

            override fun observeCurrent(): Flow<Campaign?> = flowOf(current)
        }
}
