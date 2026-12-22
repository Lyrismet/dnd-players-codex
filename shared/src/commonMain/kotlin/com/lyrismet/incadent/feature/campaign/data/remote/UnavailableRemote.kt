package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.model.Account
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf

/** the account side of a build without Firebase - iOS for now, or an Android build without its config */
object UnavailableAuthRepository : AuthRepository {
    override val isAvailable: Boolean = false

    override fun observeAccount(): Flow<Account?> = flowOf(null)

    override suspend fun signIn(): SignInResult = SignInResult.Failed

    override suspend fun signOut() = Unit
}

object UnavailableEntitlementSource : RemoteEntitlementSource {
    override fun observeFlags(uid: String): Flow<Set<String>> = flowOf(emptySet())
}

object UnavailableRecordStore : RemoteRecordStore {
    override fun listen(
        path: String,
        since: Long,
    ): Flow<List<RemoteRecord>> = emptyFlow()

    override suspend fun fetch(
        path: String,
        since: Long,
    ): List<RemoteRecord> = emptyList()

    override suspend fun cached(path: String): List<RemoteRecord> = emptyList()

    override suspend fun write(
        path: String,
        writes: List<RecordWrite>,
    ) = Unit

    override fun observeSending(root: String): Flow<SendState> = flowOf(SendState())

    override fun observeLink(path: String): Flow<RoomLink> = flowOf(RoomLink.OFFLINE)

    override fun forgetRefused(root: String) = Unit
}

// one stub per operation of the interface it implements
@Suppress("TooManyFunctions")
object UnavailableRoomSource : RemoteRoomSource {
    override suspend fun create(room: NewRoom): RoomWrite = RoomWrite.OFFLINE

    override suspend fun rename(
        roomId: String,
        name: String,
    ): RoomWrite = RoomWrite.OFFLINE

    override suspend fun findCode(code: String): CodeLookup = CodeLookup.Offline

    override suspend fun join(
        roomId: String,
        uid: String,
        name: String,
        code: String,
    ): RoomWrite = RoomWrite.OFFLINE

    override suspend fun read(roomId: String): Pair<String, List<RoomMember>>? = null

    override fun observeMemberCount(roomId: String): Flow<Int?> = flowOf(null)

    override fun observe(roomId: String): Flow<RemoteRoom?> = flowOf(null)

    override fun observeLink(roomId: String): Flow<RoomLink> = emptyFlow()

    override suspend fun setSetting(
        roomId: String,
        uid: String,
        setting: RoomSetting,
        on: Boolean,
    ) = Unit

    override suspend fun setCharacterKey(
        roomId: String,
        uid: String,
        key: String,
    ) = Unit

    override suspend fun remove(
        roomId: String,
        uid: String,
    ): RoomWrite = RoomWrite.OFFLINE

    override suspend fun readFormer(
        roomId: String,
        uid: String,
    ): RoomMember? = null

    override suspend fun clearFormer(
        roomId: String,
        uid: String,
    ) = Unit

    override suspend fun resetCode(
        roomId: String,
        code: String,
        expiresAt: Long,
    ): RoomWrite = RoomWrite.OFFLINE

    override suspend fun delete(roomId: String): RoomWrite = RoomWrite.OFFLINE

    override suspend fun stampPurge(
        roomId: String,
        collections: List<String>,
    ): RoomWrite = RoomWrite.OFFLINE
}
