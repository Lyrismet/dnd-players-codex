package com.lyrismet.incadent.feature.campaign.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import co.touchlab.kermit.Logger
import com.lyrismet.incadent.core.campaign.CurrentCampaign
import com.lyrismet.incadent.core.coroutines.DatabaseDispatcher
import com.lyrismet.incadent.core.identity.newOriginId
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.portrait.makeThumb
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.campaign.data.file.RoomCampaignCopy
import com.lyrismet.incadent.feature.campaign.data.remote.CodeLookup
import com.lyrismet.incadent.feature.campaign.data.remote.NewRoom
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRoomSource
import com.lyrismet.incadent.feature.campaign.data.remote.RoomWrite
import com.lyrismet.incadent.feature.campaign.data.remote.sync.SYNC_TABLES
import com.lyrismet.incadent.feature.campaign.domain.RoomNameStep
import com.lyrismet.incadent.feature.campaign.domain.model.Account
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.FormerCard
import com.lyrismet.incadent.feature.campaign.domain.model.JoinRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import com.lyrismet.incadent.feature.campaign.domain.model.ROOM_COPY_MILLIS
import com.lyrismet.incadent.feature.campaign.domain.model.RoomActionResult
import com.lyrismet.incadent.feature.campaign.domain.model.RoomDetails
import com.lyrismet.incadent.feature.campaign.domain.model.RoomInvite
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.lyrismet.incadent.feature.campaign.domain.room.ROOM_CODE_LIFETIME_MILLIS
import com.lyrismet.incadent.feature.campaign.domain.room.newRoomCode
import com.lyrismet.incadent.feature.campaign.domain.roomNameStep
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

// a code the server would see as a little past seven days because of a fast clock is refused, so it is cut short
private const val CLOCK_MARGIN_MILLIS = 10 * 60 * 1000L

// a code already taken by a live room is rare, a few new ones settle it
private const val CODE_ATTEMPTS = 3

@OptIn(ExperimentalTime::class, ExperimentalCoroutinesApi::class)
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
// one function per operation of the interface, the campaigns delete a run out copy with all its data
@Suppress("TooManyFunctions", "LongParameterList")
class RoomRepositoryImpl(
    private val database: AppDatabase,
    private val auth: AuthRepository,
    private val remote: RemoteRoomSource,
    private val sync: SyncRepository,
    private val current: CurrentCampaign,
    private val campaigns: CampaignRepository,
    compressor: ImageCompressor,
) : RoomRepository {
    private val queries = database.campaignQueries
    private val copier = RoomCampaignCopy(database) { full, slot -> makeThumb(full, slot, compressor) }

    override suspend fun create(
        name: String,
        sourceCampaignId: String?,
    ): CreateRoomResult {
        val account = auth.observeAccount().first() ?: return CreateRoomResult.Failed
        val roomId = newOriginId()
        val sourceKey =
            sourceCampaignId?.let {
                withContext(
                    DatabaseDispatcher,
                ) { queries.selectOriginId(it).executeAsOneOrNull() }
            }
        val expiresAt = newExpiry()
        // the campaign is made first and taken away again when the room is not, so a room never lives without one
        val campaignId =
            withContext(DatabaseDispatcher) {
                sourceCampaignId?.let { copier.copy(it, name) }
                    ?: queries.insertLive(name)
            }
        var published = RoomWrite.OFFLINE to ""
        try {
            published =
                withFreshCode {
                    remote.create(
                        NewRoom(roomId, account.uid, account.name, name, it, expiresAt, sourceKey.orEmpty()),
                    )
                }
        } finally {
            withContext(NonCancellable + DatabaseDispatcher) {
                if (published.first == RoomWrite.DONE) {
                    queries.setRoom(roomId, true, campaignId)
                } else {
                    queries.deleteById(campaignId)
                }
            }
        }
        val (write, code) = published
        return when (write) {
            RoomWrite.OFFLINE -> CreateRoomResult.Offline
            RoomWrite.DENIED -> CreateRoomResult.Failed
            RoomWrite.DONE -> CreateRoomResult.Created(campaignId, name, RoomInvite(code, expiresAt))
        }
    }

    // a taken code is the one reason the server turns a new code down, so a fresh one is tried a few times
    private suspend fun withFreshCode(write: suspend (String) -> RoomWrite): Pair<RoomWrite, String> {
        repeat(CODE_ATTEMPTS) {
            val code = newRoomCode()
            val written = write(code)
            if (written != RoomWrite.DENIED) return written to code
        }
        return RoomWrite.DENIED to ""
    }

    private fun newExpiry(): Long =
        Clock.System.now().toEpochMilliseconds() + ROOM_CODE_LIFETIME_MILLIS - CLOCK_MARGIN_MILLIS

    override suspend fun join(code: String): JoinRoomResult {
        val account = auth.observeAccount().first() ?: return JoinRoomResult.Offline
        return when (val found = remote.findCode(code)) {
            CodeLookup.Missing -> JoinRoomResult.NotFound
            CodeLookup.Offline -> JoinRoomResult.Offline
            is CodeLookup.Found -> enter(found.roomId, account, code)
        }
    }

    // a member already, from another device or before a reinstall, reads the room without joining again
    private suspend fun enter(
        roomId: String,
        account: Account,
        code: String,
    ): JoinRoomResult {
        val known = remote.read(roomId)
        val write = if (known != null) RoomWrite.DONE else remote.join(roomId, account.uid, account.name, code)
        return when (write) {
            RoomWrite.DENIED -> JoinRoomResult.Full
            RoomWrite.OFFLINE -> JoinRoomResult.Offline
            RoomWrite.DONE -> {
                val room = known ?: remote.read(roomId)
                val name = room?.first?.ifBlank { null } ?: code
                val others =
                    room
                        ?.second
                        .orEmpty()
                        .filter { it.uid != account.uid }
                        .map { it.name }
                val campaignId =
                    withContext(DatabaseDispatcher) {
                        database.transactionWithResult {
                            queries.selectIdByRoom(roomId).executeAsOneOrNull()
                                ?: queries.insertLive(name).also { queries.setRoom(roomId, false, it) }
                        }
                    }
                // a room lost earlier is listened to again
                sync.retry()
                // a member already in the room has their hero, only a new join can be a return
                val card =
                    remote
                        .takeIf { known == null }
                        ?.readFormer(roomId, account.uid)
                        ?.takeIf { it.characterKey.isNotEmpty() }
                        ?.let { FormerCard(it.characterKey, it.name) }
                JoinRoomResult.Joined(campaignId, name, others, card)
            }
        }
    }

    override fun observeMemberCounts(): Flow<Map<String, Int>> =
        combine(
            queries.selectRooms().asFlow().mapToList(DatabaseDispatcher),
            auth.observeAccount().map { it?.uid }.distinctUntilChanged(),
        ) { rooms, uid -> if (uid == null) emptyList() else rooms.map { it.id to it.room_id } }
            .distinctUntilChanged()
            .flatMapLatest { rooms ->
                if (rooms.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    combine(
                        rooms.map { (id, roomId) ->
                            remote.observeMemberCount(roomId).map { id to it }
                        },
                    ) { counts ->
                        counts.mapNotNull { (id, count) -> count?.let { id to it } }.toMap()
                    }
                }
            }

    override fun observeRoom(campaignId: String): Flow<RoomDetails?> =
        observeSeat(campaignId).flatMapLatest { seat ->
            if (seat == null) {
                flowOf(null)
            } else {
                val (roomId, uid) = seat
                remote.observe(roomId).map { it?.toDetails(uid) }
            }
        }

    // the room of a campaign and the account in it, null while either is missing
    private fun observeSeat(campaignId: String): Flow<Pair<String, String>?> {
        val roomIds =
            queries
                .selectRoomId(campaignId)
                .asFlow()
                .mapToOneOrNull(DatabaseDispatcher)
                // the copy of a deleted room is read-only, nothing of it goes to the server any more
                .map { it?.takeIf { row -> row.room_gone_at == null }?.room_id }
        return combine(roomIds, observeUid()) { roomId, uid ->
            if (roomId == null || uid == null) null else roomId to uid
        }.distinctUntilChanged()
    }

    private fun observeUid(): Flow<String?> = auth.observeAccount().map { it?.uid }.distinctUntilChanged()

    override suspend fun setSetting(
        campaignId: String,
        setting: RoomSetting,
        on: Boolean,
    ) {
        val uid = observeUid().first() ?: return
        val roomId = withContext(DatabaseDispatcher) { roomOf(campaignId) } ?: return
        remote.setSetting(roomId, uid, setting, on)
    }

    override suspend fun resetCode(campaignId: String): RoomActionResult =
        onRoom(campaignId) { roomId ->
            val expiresAt = newExpiry()
            withFreshCode { remote.resetCode(roomId, it, expiresAt) }.first
        }

    override suspend fun exclude(
        campaignId: String,
        uid: String,
    ): RoomActionResult {
        val removed = onRoom(campaignId) { remote.remove(it, uid) }
        // the old code would let them straight back in, a failed swap is reported so it can be reset by hand
        return if (removed == RoomActionResult.DONE) resetCode(campaignId) else removed
    }

    override suspend fun leave(campaignId: String): RoomActionResult {
        val uid = observeUid().first() ?: return RoomActionResult.FAILED
        return onRoom(campaignId) { remote.remove(it, uid) }
    }

    override suspend fun delete(campaignId: String): RoomActionResult =
        onRoom(campaignId) { roomId ->
            remote.delete(roomId).also {
                if (it == RoomWrite.DONE) {
                    withContext(DatabaseDispatcher) { queries.setRoom(null, false, campaignId) }
                    // the room is gone already, a failed stamp is logged and leaves that part of the backup without an end date
                    remote.stampPurge(roomId, SYNC_TABLES.map { table -> table.collection })
                }
            }
        }

    override suspend fun keepAsLocal(campaignId: String) {
        withContext(DatabaseDispatcher) { queries.setRoom(null, false, campaignId) }
    }

    override suspend fun keepCopy(campaignId: String) {
        withContext(DatabaseDispatcher) { queries.setStatus(CampaignStatus.ARCHIVED, campaignId) }
    }

    override suspend fun reclaimCharacter(
        campaignId: String,
        memberId: Long,
    ) {
        withContext(DatabaseDispatcher) {
            val party = database.partyMemberQueries
            party.transaction {
                party.markPlayerCharacter(memberId)
                party.clearOtherPlayerCharacters(memberId, campaignId)
            }
        }
        val uid = observeUid().first() ?: return
        withContext(DatabaseDispatcher) { roomOf(campaignId) }?.let { remote.clearFormer(it, uid) }
    }

    private suspend fun onRoom(
        campaignId: String,
        change: suspend (String) -> RoomWrite,
    ): RoomActionResult {
        val roomId = withContext(DatabaseDispatcher) { roomOf(campaignId) } ?: return RoomActionResult.FAILED
        return when (change(roomId)) {
            RoomWrite.DONE -> RoomActionResult.DONE
            RoomWrite.DENIED -> RoomActionResult.FAILED
            RoomWrite.OFFLINE -> RoomActionResult.OFFLINE
        }
    }

    override suspend fun addMyCharacter(
        campaignId: String,
        character: MyCharacter,
    ) {
        val player =
            auth
                .observeAccount()
                .first()
                ?.name
                .orEmpty()
        withContext(DatabaseDispatcher) {
            val party = database.partyMemberQueries
            party.transaction {
                insertMine(campaignId, character, player)
                // one "я" per campaign, a hero added on rejoining takes the mark from the old one
                party.clearOtherPlayerCharacters(party.lastInsertRowId().executeAsOne(), campaignId)
            }
        }
    }

    private fun insertMine(
        campaignId: String,
        character: MyCharacter,
        player: String,
    ) {
        database.partyMemberQueries.insert(
            character.name.trim(),
            character.characterClass.trim(),
            "",
            character.race.trim(),
            character.level?.toLong(),
            player,
            true,
            PartyPresence.IN,
            character.hpMax?.toLong(),
            character.hpMax?.toLong(),
            "",
            null,
            null,
            campaignId,
            newOriginId(),
            "",
            null,
            "",
        )
    }

    override suspend fun syncOpenRoom() {
        dropRunOutCopies()
        current.id
            .flatMapLatest { id ->
                if (id == null) flowOf(null) else observeSeat(id).map { seat -> seat?.let { id to it } }
            }.distinctUntilChanged()
            .collectLatest { open ->
                val (campaignId, seat) = open ?: return@collectLatest
                val (roomId, uid) = seat
                coroutineScope {
                    launch { publishCharacter(campaignId, uid, roomId) }
                    launch { keepName(campaignId, uid, roomId) }
                    // a failed sync waits for the next open or sign-in instead of taking the app down
                    try {
                        sync.syncRoom(campaignId, roomId)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (
                        @Suppress("TooGenericExceptionCaught") error: Exception,
                    ) {
                        Logger.w(error) { "room sync stopped" }
                    }
                }
            }
    }

    private suspend fun dropRunOutCopies() {
        val now = Clock.System.now().toEpochMilliseconds()
        val ended =
            withContext(DatabaseDispatcher) {
                queries.selectGoneBefore(now - ROOM_COPY_MILLIS).executeAsList()
            }
        ended.forEach { campaigns.deleteWithData(it) }
    }

    // the owner names the room after the campaign, every other member's campaign follows the room
    private suspend fun keepName(
        campaignId: String,
        uid: String,
        roomId: String,
    ) {
        val names = queries.selectName(campaignId).asFlow().mapToOneOrNull(DatabaseDispatcher)
        combine(names, remote.observe(roomId)) { name, room ->
            room?.let { if (name == null) null else roomNameStep(name, it.name, it.ownerUid, uid) }
        }.distinctUntilChanged().collect { step ->
            when (step) {
                is RoomNameStep.Send -> remote.rename(roomId, step.name)
                is RoomNameStep.Take -> withContext(DatabaseDispatcher) { queries.rename(step.name, campaignId) }
                null -> Unit
            }
        }
    }

    // the party sees which record is this member's, a device that has not marked "я" leaves the last word as it is
    private suspend fun publishCharacter(
        campaignId: String,
        uid: String,
        roomId: String,
    ) {
        database.partyMemberQueries
            .selectMyKey(campaignId)
            .asFlow()
            .mapToOneOrNull(DatabaseDispatcher)
            .filterNotNull()
            .distinctUntilChanged()
            .collect { remote.setCharacterKey(roomId, uid, it) }
    }

    private fun roomOf(campaignId: String): String? = queries.selectRoomId(campaignId).executeAsOneOrNull()?.room_id
}
