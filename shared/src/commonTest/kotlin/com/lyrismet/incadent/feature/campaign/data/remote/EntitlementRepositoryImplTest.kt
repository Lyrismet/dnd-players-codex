package com.lyrismet.incadent.feature.campaign.data.remote

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EntitlementRepositoryImplTest {
    private val auth = FakeAuthRepository()
    private val source = FakeEntitlementSource()
    private val repository = EntitlementRepositoryImpl(auth, source)

    @Test
    fun `signed out has no right to create rooms`() =
        runTest {
            source.flags.value = mapOf(TestAccount.uid to setOf(SYNC_FLAG))
            repository.observeCanCreateRooms().test {
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the sync flag of the signed in account grants the right and signing out takes it away`() =
        runTest {
            source.flags.value = mapOf(TestAccount.uid to setOf(SYNC_FLAG))
            repository.observeCanCreateRooms().test {
                assertFalse(awaitItem())
                auth.account.value = TestAccount
                assertTrue(awaitItem())
                auth.account.value = null
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `other flags or the sync of another account give no right`() =
        runTest {
            source.flags.value = mapOf(TestAccount.uid to setOf("pro"), "someone" to setOf(SYNC_FLAG))
            auth.account.value = TestAccount
            repository.observeCanCreateRooms().test {
                assertFalse(awaitItem())
                source.flags.value = mapOf(TestAccount.uid to setOf("pro", SYNC_FLAG))
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }
}
