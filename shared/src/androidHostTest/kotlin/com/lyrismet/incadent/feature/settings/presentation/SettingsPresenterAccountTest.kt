package com.lyrismet.incadent.feature.settings.presentation

import com.lyrismet.incadent.feature.campaign.data.remote.EntitlementRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.remote.FakeAuthRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeEntitlementSource
import com.lyrismet.incadent.feature.campaign.data.remote.FakeSyncRepository
import com.lyrismet.incadent.feature.campaign.data.remote.SYNC_FLAG
import com.lyrismet.incadent.feature.campaign.data.remote.TestAccount
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountEvent
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountSheet
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountState
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.withAndroidLocals
import com.slack.circuit.test.test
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

    private fun presenter(fakeAuth: FakeAuthRepository = auth) =
        settingsPresenter(auth = fakeAuth, entitlements = EntitlementRepositoryImpl(fakeAuth, source), sync = sync)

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
}
