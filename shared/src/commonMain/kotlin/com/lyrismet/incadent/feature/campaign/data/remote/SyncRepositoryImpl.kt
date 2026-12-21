package com.lyrismet.incadent.feature.campaign.data.remote

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import app.cash.sqldelight.db.SqlDriver
import co.touchlab.kermit.Logger
import com.lyrismet.incadent.core.campaign.CurrentCampaign
import com.lyrismet.incadent.core.coroutines.DatabaseDispatcher
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.campaign.data.remote.sync.OWN_TABLES
import com.lyrismet.incadent.feature.campaign.data.remote.sync.SHEET_TABLES
import com.lyrismet.incadent.feature.campaign.data.remote.sync.SyncEngine
import com.lyrismet.incadent.feature.campaign.data.remote.sync.SyncLibrary
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import com.lyrismet.incadent.feature.campaign.domain.model.isGone
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.lyrismet.incadent.feature.campaign.domain.room.syncStatuses
import com.russhwolf.settings.ObservableSettings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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
// the room, the sheet in it and the own campaigns each have one entry point
@Suppress("TooManyFunctions", "LongParameterList")
class SyncRepositoryImpl(
    private val database: AppDatabase,
    private val driver: SqlDriver,
    private val store: RemoteRecordStore,
    private val rooms: RemoteRoomSource,
    private val auth: AuthRepository,
    private val entitlements: EntitlementRepository,
    private val campaigns: CampaignRepository,
    private val current: CurrentCampaign,
    private val settings: ObservableSettings,
) : SyncRepository {
    private val status = MutableStateFlow<RoomSync?>(null)
    private val retries = MutableStateFlow(0)

    override fun observeStatus(): StateFlow<RoomSync?> = status

    override fun retry() {
        retries.update { it + 1 }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeUnsent(): Flow<Int> =
        auth
            .observeAccount()
            .map { it?.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid == null) {
                    flowOf(0)
                } else {
                    combine(store.observeSending(ROOMS), store.observeSending(personalRoot(uid))) { room, own ->
                        room.waiting + own.waiting
                    }
                }
            }

    override suspend fun syncRoom(
        campaignId: String,
        roomId: String,
    ) {
        val uid = auth.observeAccount().first()?.uid ?: return
        val root = "$ROOMS/$roomId"
        // the sheet in a room is the player's own, it travels between the devices of the account and never to the room
        val sheetRoot = sheetRoot(uid, roomId).takeIf { entitlements.observeCanCreateRooms().first() }
        val roots = listOfNotNull(root, sheetRoot)
        keepInStep(campaignId, roots, { scope -> roomLink(campaignId, roomId, scope) }) {
            coroutineScope {
                sheetRoot?.let {
                    launch {
                        SyncEngine(database, driver, store, it, campaignId, uid, SHEET_TABLES).run()
                    }
                }
                SyncEngine(database, driver, store, root, campaignId, uid).run()
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun syncPersonal() {
        combine(auth.observeAccount().map { it?.uid }, entitlements.observeCanCreateRooms()) { uid, right ->
            uid?.takeIf { right }
        }.distinctUntilChanged().collectLatest { uid ->
            if (uid != null) {
                coroutineScope {
                    launch { library(uid) }
                    current.id
                        .flatMapLatest { id -> id?.let(::ownCampaign) ?: flowOf(null) }
                        .distinctUntilChanged()
                        .collectLatest { id -> if (id != null) syncOwn(uid, id) }
                }
            }
        }
    }

    // the list of campaigns, then one read of each one not open, those the account brings later too
    private suspend fun library(uid: String) =
        withContext(DatabaseDispatcher) {
            val library =
                SyncLibrary(
                    database,
                    store,
                    "${personalRoot(uid)}/campaigns",
                    settings,
                    { roomId -> rooms.read(roomId) != null },
                    campaigns::deleteWithData,
                )
            guarded("campaigns of the account") { library.start() }
            coroutineScope {
                launch { guarded("campaigns of the account") { library.run() } }
                val pulled = mutableSetOf<String>()
                database.campaignQueries
                    .selectForLibrary()
                    .asFlow()
                    .mapToList(DatabaseDispatcher)
                    .collect { rows ->
                        rows
                            .filter { it.id != current.id.value && pulled.add(it.id) }
                            .forEach { row ->
                                guarded("reading ${row.id}") { engines(uid, row.id, row.room_id).forEach { it.pull() } }
                            }
                    }
            }
        }

    // the engines that keep a campaign in step, a room has its sheet apart under the account
    private fun engines(
        uid: String,
        campaignId: String,
        roomId: String?,
    ): List<SyncEngine> =
        if (roomId == null) {
            listOf(SyncEngine(database, driver, store, ownRoot(uid, campaignId), campaignId, uid, OWN_TABLES))
        } else {
            listOf(
                SyncEngine(database, driver, store, "$ROOMS/$roomId", campaignId, uid),
                SyncEngine(database, driver, store, sheetRoot(uid, roomId), campaignId, uid, SHEET_TABLES),
            )
        }

    // the id of the open campaign while it is not a room
    private fun ownCampaign(id: String): Flow<String?> =
        database.campaignQueries
            .selectRoomId(id)
            .asFlow()
            .mapToOneOrNull(DatabaseDispatcher)
            .map { row -> id.takeIf { row != null && row.room_id == null } }

    private suspend fun syncOwn(
        uid: String,
        campaignId: String,
    ) {
        val root = ownRoot(uid, campaignId)
        keepInStep(
            campaignId,
            listOf(root),
            { scope -> store.observeLink(root).stateIn(scope, SharingStarted.Eagerly, RoomLink.CONNECTING) },
        ) {
            SyncEngine(database, driver, store, root, campaignId, uid, OWN_TABLES).run()
        }
    }

    // publishes the status of the campaign while [engine] runs, a link that is gone stops it, a retry starts it over
    private suspend fun keepInStep(
        campaignId: String,
        roots: List<String>,
        link: (CoroutineScope) -> StateFlow<RoomLink>,
        engine: suspend () -> Unit,
    ) {
        try {
            retries.collectLatest {
                roots.forEach(store::forgetRefused)
                coroutineScope {
                    val broken = MutableStateFlow(false)
                    val links = link(this)
                    val sends =
                        combine(roots.map(store::observeSending) + broken.map { SendState(broken = it) }) { states ->
                            SendState(
                                waiting = states.sumOf { it.waiting },
                                refused = states.any { it.refused },
                                broken = states.any { it.broken },
                            )
                        }
                    launch { syncStatuses(links, sends).collect { status.value = RoomSync(campaignId, it) } }
                    links.map { it.isGone() }.distinctUntilChanged().collectLatest { lost ->
                        if (!lost && !guarded("sync of $campaignId") { withContext(DatabaseDispatcher) { engine() } }) {
                            broken.value = true
                        }
                    }
                }
            }
        } finally {
            // the room and the own campaign sync apart, the one that ends clears only its own status
            status.update { if (it?.campaignId == campaignId) null else it }
        }
    }

    // what the server says of the room, a room that is gone is not synced
    private fun roomLink(
        campaignId: String,
        roomId: String,
        scope: CoroutineScope,
    ): StateFlow<RoomLink> =
        // a reopened listener answers from the cache first, that says nothing about a room the server refused
        rooms
            .observeLink(roomId)
            .runningReduce { last, next -> if (last.isGone() && next == RoomLink.OFFLINE) last else next }
            .onEach { if (it == RoomLink.DELETED) markGone(campaignId) }
            .stateIn(scope, SharingStarted.Eagerly, RoomLink.CONNECTING)

    // false once [block] failed, the failure is logged
    private suspend fun guarded(
        what: String,
        block: suspend () -> Unit,
    ): Boolean =
        try {
            block()
            true
        } catch (error: CancellationException) {
            throw error
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            Logger.w(error) { "$what stopped" }
            false
        }

    // the copy of a deleted room is counted from the first time this device hears of it
    @OptIn(ExperimentalTime::class)
    private suspend fun markGone(campaignId: String) =
        withContext(DatabaseDispatcher) {
            database.campaignQueries.markRoomGone(Clock.System.now().toEpochMilliseconds(), campaignId)
        }

    private companion object {
        const val ROOMS = "rooms"

        fun personalRoot(uid: String) = "users/$uid"

        fun sheetRoot(
            uid: String,
            roomId: String,
        ) = "${personalRoot(uid)}/sheets/$roomId"

        fun ownRoot(
            uid: String,
            campaignId: String,
        ) = "${personalRoot(uid)}/campaigns/$campaignId"
    }
}
