package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class EntitlementRepositoryImpl(
    private val auth: AuthRepository,
    private val source: RemoteEntitlementSource,
) : EntitlementRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCanCreateRooms(): Flow<Boolean> =
        auth
            .observeAccount()
            .map { it?.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                uid?.let { source.observeFlags(it).map { flags -> SYNC_FLAG in flags } }
                    ?: flowOf(false)
            }.distinctUntilChanged()
}
