package com.lyrismet.incadent.feature.campaign.presentation.account

import com.lyrismet.incadent.feature.campaign.data.remote.FakeAuthRepository
import com.lyrismet.incadent.feature.campaign.data.remote.TestAccount
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AccountControllerTest {
    private val auth = FakeAuthRepository()
    private var signedOutToasts = 0
    private val controller = AccountController(auth) { signedOutToasts++ }

    private fun TestScope.send(
        event: AccountEvent,
        state: AccountState = AccountState.SignedOut,
    ) {
        controller.onEvent(event, state, this)
        runCurrent()
    }

    @Test
    fun `the row opens the sign in sheet while signed out and the account sheet once in`() =
        runTest {
            send(AccountEvent.Opened)
            assertEquals(AccountSheet.SignIn(), controller.sheet)
            send(AccountEvent.Opened, AccountState.SignedIn(TestAccount, canCreateRooms = false))
            assertEquals(AccountSheet.Details, controller.sheet)
        }

    @Test
    fun `a successful sign in shows busy then closes the sheet`() =
        runTest {
            val pending = CompletableDeferred<SignInResult>()
            auth.pending = pending
            send(AccountEvent.Opened)
            send(AccountEvent.SignInClicked)
            assertEquals(AccountSheet.SignIn(busy = true), controller.sheet)
            pending.complete(SignInResult.Success)
            runCurrent()
            assertNull(controller.sheet)
            assertEquals(TestAccount, auth.account.value)
        }

    @Test
    fun `a failed sign in keeps the sheet with the error and a cancelled one without it`() =
        runTest {
            auth.nextResult = SignInResult.Failed
            send(AccountEvent.Opened)
            send(AccountEvent.SignInClicked)
            assertEquals(AccountSheet.SignIn(failed = true), controller.sheet)
            auth.nextResult = SignInResult.Cancelled
            send(AccountEvent.SignInClicked)
            assertEquals(AccountSheet.SignIn(), controller.sheet)
        }

    @Test
    fun `a sign in that ends after the sheet closed does not reopen it`() =
        runTest {
            val pending = CompletableDeferred<SignInResult>()
            auth.pending = pending
            send(AccountEvent.Opened)
            send(AccountEvent.SignInClicked)
            send(AccountEvent.Dismissed)
            pending.complete(SignInResult.Failed)
            runCurrent()
            assertNull(controller.sheet)
        }

    @Test
    fun `a second sign in does not start while the first is still running`() =
        runTest {
            val pending = CompletableDeferred<SignInResult>()
            auth.pending = pending
            send(AccountEvent.Opened)
            send(AccountEvent.SignInClicked)
            send(AccountEvent.Dismissed)
            send(AccountEvent.Opened)
            assertEquals(AccountSheet.SignIn(busy = true), controller.sheet)
            send(AccountEvent.SignInClicked)
            assertEquals(1, auth.signIns)
            pending.complete(SignInResult.Success)
            runCurrent()
            assertNull(controller.sheet)
        }

    @Test
    fun `a sign in that throws shows the error instead of a spinning button`() =
        runTest {
            auth.failure = IllegalStateException("sdk")
            send(AccountEvent.Opened)
            // the guarded scope of a presenter swallows the failure after reporting it
            val swallowing =
                CoroutineScope(
                    StandardTestDispatcher(testScheduler) + CoroutineExceptionHandler { _, _ -> },
                )
            controller.onEvent(AccountEvent.SignInClicked, AccountState.SignedOut, swallowing)
            runCurrent()
            assertEquals(AccountSheet.SignIn(failed = true), controller.sheet)
        }

    @Test
    fun `signing out asks first then leaves the account with a toast`() =
        runTest {
            auth.account.value = TestAccount
            val signedIn = AccountState.SignedIn(TestAccount, canCreateRooms = true)
            send(AccountEvent.Opened, signedIn)
            send(AccountEvent.SignOutClicked, signedIn)
            assertEquals(AccountSheet.SignOut, controller.sheet)
            assertEquals(0, auth.signOuts)
            send(AccountEvent.SignOutConfirmed, signedIn)
            assertNull(controller.sheet)
            assertNull(auth.account.value)
            assertEquals(1, auth.signOuts)
            assertEquals(1, signedOutToasts)
        }
}
