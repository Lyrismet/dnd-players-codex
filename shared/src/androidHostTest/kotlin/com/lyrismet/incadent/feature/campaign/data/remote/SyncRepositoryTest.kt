package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.data.remote.sync.FakeDevice
import com.lyrismet.incadent.feature.campaign.data.remote.sync.FakeServer
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.persistence.TestDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SyncRepositoryTest {
    private val db = TestDatabase()
    private val device = FakeDevice(FakeServer())
    private val link = MutableStateFlow(RoomLink.ONLINE)
    private val rooms =
        object : RemoteRoomSource by UnavailableRoomSource {
            override fun observeLink(roomId: String): Flow<RoomLink> = link
        }
    private val repository =
        SyncRepositoryImpl(
            db.database,
            db.driver,
            device,
            rooms,
            FakeAuthRepository().also { it.account.value = TestAccount },
        )

    @Test
    fun `a retry clears a refusal and leaving the campaign clears the status`() =
        runTest {
            val running = launch { repository.syncRoom(TestDatabase.FIRST_CAMPAIGN, "r1") }
            val status = repository.observeStatus()
            status.first { it?.status == SyncStatus.Synced }

            device.sending.value = SendState(refused = true)
            status.first { it?.status == SyncStatus.Failed }
            repository.retry()
            status.first { it?.status == SyncStatus.Synced }

            link.value = RoomLink.LOST
            status.first { it?.status == SyncStatus.Unavailable }
            running.cancel()
            running.join()

            assertNull(status.first())
        }
}
