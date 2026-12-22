package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.CampaignRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.remote.sync.FakeDevice
import com.lyrismet.incadent.feature.campaign.data.remote.sync.FakeServer
import com.lyrismet.incadent.feature.campaign.data.remote.sync.OWN_TABLES
import com.lyrismet.incadent.feature.campaign.data.remote.sync.SyncPeer
import com.lyrismet.incadent.feature.campaign.data.remote.sync.settle
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.persistence.TestDatabase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SyncRepositoryTest {
    private val db = TestDatabase()
    private val server = FakeServer()
    private val device = FakeDevice(server)
    private val link = MutableStateFlow(RoomLink.ONLINE)
    private val rooms =
        object : RemoteRoomSource by UnavailableRoomSource {
            override fun observeLink(roomId: String): Flow<RoomLink> = link
        }
    private val repository = repository(device, FakeAuthRepository().also { it.account.value = TestAccount })

    private fun repository(
        store: RemoteRecordStore,
        auth: FakeAuthRepository,
        rights: FakeEntitlementSource = FakeEntitlementSource(),
    ) = SyncRepositoryImpl(
        db.database,
        db.driver,
        store,
        rooms,
        auth,
        EntitlementRepositoryImpl(auth, rights),
        CampaignRepositoryImpl(db.database, db.current, AppPreferencesRepositoryImpl(MapSettings())),
        db.current,
        MapSettings(),
    )

    @Test
    fun `signing out stops the personal sync and keeps the own campaigns`() =
        runTest {
            val auth = FakeAuthRepository().also { it.account.value = TestAccount }
            val rights = FakeEntitlementSource().also { it.flags.value = mapOf(TestAccount.uid to setOf(SYNC_FLAG)) }
            val personal = repository(device, auth, rights)
            val before =
                db.database.campaignQueries
                    .selectForLibrary()
                    .executeAsList()
                    .map { it.id }
            val running = launch { personal.syncPersonal() }
            personal.observeStatus().first { it?.status == SyncStatus.Synced }

            auth.account.value = null
            personal.observeStatus().first { it == null }
            running.cancel()
            running.join()

            assertEquals(
                before,
                db.database.campaignQueries
                    .selectForLibrary()
                    .executeAsList()
                    .map { it.id },
            )
        }

    @Test
    fun `a new phone fills the own campaigns it was never opened in`() =
        runTest {
            val old = SyncPeer(server, AWAY, TestAccount.uid)
            old.addNpc("Bob")
            backgroundScope.launch {
                old.library("users/${TestAccount.uid}/campaigns").run {
                    start()
                    run()
                }
            }
            backgroundScope.launch { old.engine("users/${TestAccount.uid}/campaigns/$AWAY", OWN_TABLES).run() }
            settle()
            val auth = FakeAuthRepository().also { it.account.value = TestAccount }
            val rights = FakeEntitlementSource().also { it.flags.value = mapOf(TestAccount.uid to setOf(SYNC_FLAG)) }

            val running = launch { repository(device, auth, rights).syncPersonal() }
            withContext(Dispatchers.Default) {
                withTimeout(10.seconds) {
                    while (db.database.npcQueries
                            .selectAll(AWAY)
                            .executeAsList()
                            .isEmpty()
                    ) {
                        delay(50)
                    }
                }
            }
            running.cancel()

            assertEquals(TestDatabase.FIRST_CAMPAIGN, db.current.id.value)
        }

    @Test
    fun `the unsent count adds the personal changes to the room ones`() =
        runTest {
            val store =
                object : RemoteRecordStore by device {
                    override fun observeSending(root: String): Flow<SendState> =
                        flowOf(SendState(waiting = if (root.startsWith("users/${TestAccount.uid}")) 2 else 1))
                }
            val auth = FakeAuthRepository().also { it.account.value = TestAccount }

            assertEquals(3, repository(store, auth).observeUnsent().first())
            auth.account.value = null
            assertEquals(0, repository(store, auth).observeUnsent().first())
        }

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
            db.database.campaignQueries.setRoom("r1", false, TestDatabase.FIRST_CAMPAIGN)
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

private const val AWAY = "away"
