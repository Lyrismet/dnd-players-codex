package com.lyrismet.incadent.feature.campaign.domain.room

import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SyncStatusesTest {
    private val link = MutableStateFlow(RoomLink.ONLINE)
    private val send = MutableStateFlow(SendState())
    private val seen = mutableListOf<SyncStatus>()

    private fun TestScope.watch() {
        backgroundScope.launch { syncStatuses(link, send).collect { seen += it } }
        runCurrent()
    }

    private fun TestScope.wait(seconds: Int) {
        advanceTimeBy(seconds * 1_000L)
        runCurrent()
    }

    @Test
    fun `a change the server takes soon is only syncing`() =
        runTest {
            watch()
            send.value = SendState(waiting = 1)
            wait(1)
            send.value = SendState()
            runCurrent()

            assertEquals(listOf(SyncStatus.Synced, SyncStatus.Syncing, SyncStatus.Synced), seen)
        }

    @Test
    fun `a change that stays unsent is counted as waiting`() =
        runTest {
            watch()
            send.value = SendState(waiting = 3)
            wait(6)

            assertEquals(SyncStatus.Pending(3), seen.last())
        }

    @Test
    fun `offline shows only once it lasts and syncs again when the network is back`() =
        runTest {
            watch()
            link.value = RoomLink.OFFLINE
            wait(1)
            assertEquals(SyncStatus.Syncing, seen.last())

            wait(3)
            assertEquals(SyncStatus.Offline, seen.last())

            link.value = RoomLink.ONLINE
            runCurrent()
            assertEquals(SyncStatus.Synced, seen.last())
        }

    @Test
    fun `without a network the unsent changes are not counted`() =
        runTest {
            watch()
            link.value = RoomLink.OFFLINE
            send.value = SendState(waiting = 2)
            wait(6)

            assertEquals(SyncStatus.Offline, seen.last())
        }

    @Test
    fun `a short lost answer is not told`() =
        runTest {
            watch()
            link.value = RoomLink.LOST
            wait(1)
            link.value = RoomLink.ONLINE
            wait(5)

            assertEquals(listOf(SyncStatus.Synced, SyncStatus.Syncing, SyncStatus.Synced), seen)
        }

    @Test
    fun `a refused change is an error until the room itself is gone`() =
        runTest {
            watch()
            send.value = SendState(refused = true)
            runCurrent()
            assertEquals(SyncStatus.Failed(refused = true), seen.last())

            send.value = SendState(broken = true)
            runCurrent()
            assertEquals(SyncStatus.Failed(refused = false), seen.last())

            link.value = RoomLink.LOST
            wait(4)
            assertEquals(SyncStatus.Unavailable, seen.last())
        }
}
