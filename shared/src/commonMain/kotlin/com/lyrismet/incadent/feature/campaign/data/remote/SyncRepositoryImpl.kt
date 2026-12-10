package com.lyrismet.incadent.feature.campaign.data.remote

import app.cash.sqldelight.db.SqlDriver
import com.lyrismet.incadent.core.coroutines.DatabaseDispatcher
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.campaign.data.remote.sync.SyncEngine
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SyncRepositoryImpl(
    private val database: AppDatabase,
    private val driver: SqlDriver,
    private val store: RemoteRecordStore,
    private val auth: AuthRepository,
) : SyncRepository {
    override suspend fun syncRoom(
        campaignId: String,
        roomId: String,
    ) {
        val uid = auth.observeAccount().first()?.uid ?: return
        withContext(DatabaseDispatcher) {
            SyncEngine(database, driver, store, "rooms/$roomId", campaignId, uid).run()
        }
    }
}
