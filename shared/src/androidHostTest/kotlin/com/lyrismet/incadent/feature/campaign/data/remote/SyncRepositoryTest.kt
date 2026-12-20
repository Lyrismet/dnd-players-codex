package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.CampaignRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.remote.sync.FakeDevice
import com.lyrismet.incadent.feature.campaign.data.remote.sync.FakeServer
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.persistence.TestDatabase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SyncRepositoryTest {
    private val db = TestDatabase()
    private val device = FakeDevice(FakeServer())
    private val link = MutableStateFlow(RoomLink.ONLINE)
    private val rooms =
        object : RemoteRoomSource by UnavailableRoomSource {
            override fun observeLink(roomId: String): Flow<RoomLink> = link
        }
    private val repository = repository(device, FakeAuthRepository().also { it.account.value = TestAccount })

    private fun repository(
        store: RemoteRecordStore,
        auth: FakeAuthRepository,
    ) = SyncRepositoryImpl(
        db.database,
        db.driver,
        store,
        rooms,
        auth,
        EntitlementRepositoryImpl(auth, FakeEntitlementSource()),
        CampaignRepositoryImpl(db.database, db.current, AppPreferencesRepositoryImpl(MapSettings())),
        db.current,
    )

    @Test
    fun `a retry clears a refusal and leaving the campaign clears the status`() =
        runTest {
            val running = launch { repository.syncRoom(TestDatabase.FIRST_CAMPAIGN, "r1") }
            val status = repository.observeStatus()
            status.first { it?.status == SyncStatus.Synced }

            device.sending.value = SendState(refused = true)
            status.first { it?.status == SyncStatus.Failed(refused = true) }
            repository.retry()
            status.first { it?.status == SyncStatus.Synced }

            link.value = RoomLink.LOST
            status.first { it?.status == SyncStatus.Unavailable }
            // the cached copy a reopened listener gives must not bring the room back
            link.value = RoomLink.OFFLINE
            delay(1.seconds)
            assertEquals(SyncStatus.Unavailable, status.first()?.status)
            running.cancel()
            running.join()

            assertNull(status.first())
        }

    @Test
    fun `a broken sync is an error and a retry starts the engine again`() =
        runTest {
            var fails = true
            val store =
                object : RemoteRecordStore by device {
                    override suspend fun cached(path: String): List<RemoteRecord> {
                        check(!fails) { "broken cache" }
                        return device.cached(path)
                    }
                }
            val account = FakeAuthRepository().also { it.account.value = TestAccount }
            val repository = repository(store, account)
            val running = launch { repository.syncRoom(TestDatabase.FIRST_CAMPAIGN, "r1") }
            val status = repository.observeStatus()
            status.first { it?.status == SyncStatus.Failed(refused = false) }

            fails = false
            repository.retry()
            status.first { it?.status == SyncStatus.Synced }
            running.cancel()
        }

    @Test
    fun `a deleted room marks its campaign as a copy once`() =
        runTest {
            val running = launch { repository.syncRoom(TestDatabase.FIRST_CAMPAIGN, "r1") }
            val status = repository.observeStatus()
            status.first { it?.status == SyncStatus.Synced }
            link.value = RoomLink.DELETED
            status.first { it?.status == SyncStatus.Unavailable }
            val gone = goneAt()
            assertNotNull(gone)
            link.value = RoomLink.OFFLINE
            link.value = RoomLink.DELETED
            delay(1.seconds)
            assertEquals(gone, goneAt())
            running.cancel()
        }

    private fun goneAt(): Long? =
        db.database.campaignQueries
            .selectSummaries()
            .executeAsList()
            .single { it.id == TestDatabase.FIRST_CAMPAIGN }
            .room_gone_at
}
