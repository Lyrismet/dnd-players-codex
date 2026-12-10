package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.model.Account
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

    override suspend fun cached(path: String): List<RemoteRecord> = emptyList()

    override suspend fun write(
        path: String,
        writes: List<RecordWrite>,
    ) = Unit
}

object UnavailableRoomSource : RemoteRoomSource {
    override suspend fun create(room: NewRoom): RoomWrite = RoomWrite.OFFLINE

    override suspend fun findCode(code: String): CodeLookup = CodeLookup.Offline

    override suspend fun join(
        roomId: String,
        uid: String,
        name: String,
        code: String,
    ): RoomWrite = RoomWrite.OFFLINE

    override suspend fun read(roomId: String): Pair<String, List<RoomMember>>? = null

    override fun observeMemberCount(roomId: String): Flow<Int?> = flowOf(null)

    override suspend fun setShowCharacter(
        roomId: String,
        uid: String,
        show: Boolean,
    ) = Unit
}
