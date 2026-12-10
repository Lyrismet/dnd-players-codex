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
