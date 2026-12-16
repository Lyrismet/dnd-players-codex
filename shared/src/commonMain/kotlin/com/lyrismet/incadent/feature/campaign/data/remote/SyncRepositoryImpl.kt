package com.lyrismet.incadent.feature.campaign.data.remote

import app.cash.sqldelight.db.SqlDriver
import co.touchlab.kermit.Logger
import com.lyrismet.incadent.core.coroutines.DatabaseDispatcher
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.campaign.data.remote.sync.SyncEngine
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import com.lyrismet.incadent.feature.campaign.domain.model.isGone
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.lyrismet.incadent.feature.campaign.domain.room.syncStatuses
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SyncRepositoryImpl(
    private val database: AppDatabase,
    private val driver: SqlDriver,
    private val store: RemoteRecordStore,
    private val rooms: RemoteRoomSource,
    private val auth: AuthRepository,
) : SyncRepository {
    private val status = MutableStateFlow<RoomSync?>(null)
    private val retries = MutableStateFlow(0)

    override fun observeStatus(): StateFlow<RoomSync?> = status

    override fun retry() {
        retries.update { it + 1 }
    }

    override suspend fun syncRoom(
        campaignId: String,
        roomId: String,
    ) {
        val uid = auth.observeAccount().first()?.uid ?: return
        val root = "rooms/$roomId"
        try {
            retries.collectLatest {
                store.forgetRefused(root)
                watch(campaignId, roomId, root) { broken ->
                    try {
                        withContext(DatabaseDispatcher) {
                            SyncEngine(database, driver, store, root, campaignId, uid).run()
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (
                        @Suppress("TooGenericExceptionCaught") error: Exception,
                    ) {
                        Logger.w(error) { "room sync stopped" }
                        broken.value = true
                    }
                }
            }
        } finally {
            status.value = null
        }
    }

    // publishes the status of the room while [engine] runs, a room that is gone is not synced
    private suspend fun watch(
        campaignId: String,
        roomId: String,
        root: String,
        engine: suspend (broken: MutableStateFlow<Boolean>) -> Unit,
    ) = coroutineScope {
        val broken = MutableStateFlow(false)
        // a reopened listener answers from the cache first, that says nothing about a room the server refused
        val link =
            rooms
                .observeLink(roomId)
                .runningReduce { last, next -> if (last.isGone() && next == RoomLink.OFFLINE) last else next }
                .onEach { if (it == RoomLink.DELETED) markGone(campaignId) }
                .stateIn(this, SharingStarted.Eagerly, RoomLink.CONNECTING)
        val sends =
            combine(store.observeSending(root), broken) { send, failed ->
                send.copy(broken = failed)
            }
        launch { syncStatuses(link, sends).collect { status.value = RoomSync(campaignId, it) } }
        link.map { it.isGone() }.distinctUntilChanged().collectLatest { lost ->
            if (!lost) engine(broken)
        }
    }

    // the copy of a deleted room is counted from the first time this device hears of it
    @OptIn(ExperimentalTime::class)
    private suspend fun markGone(campaignId: String) =
        withContext(DatabaseDispatcher) {
            database.campaignQueries.markRoomGone(Clock.System.now().toEpochMilliseconds(), campaignId)
        }
}
