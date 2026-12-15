package com.lyrismet.incadent.di

import app.cash.sqldelight.db.SqlDriver
import com.lyrismet.incadent.core.appinfo.LatestVersionSource
import com.lyrismet.incadent.core.appinfo.UpdatePolicy
import com.lyrismet.incadent.core.coroutines.AppCoroutineScope
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteEntitlementSource
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteFactory
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRecordStore
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRoomSource
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.domain.repository.ItemRepository
import com.lyrismet.incadent.feature.codex.domain.repository.LocationRepository
import com.lyrismet.incadent.feature.codex.domain.repository.NpcMergeRepository
import com.lyrismet.incadent.feature.codex.domain.repository.NpcRepository
import com.lyrismet.incadent.feature.codex.domain.repository.PartyRepository
import com.lyrismet.incadent.feature.codex.domain.repository.QuestRepository
import com.lyrismet.incadent.feature.codex.domain.repository.RecordEditRepository
import com.lyrismet.incadent.feature.codex.domain.repository.SpeciesRepository
import com.lyrismet.incadent.persistence.DatabaseDriverFactory
import com.lyrismet.incadent.persistence.createAppDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** bindings for objects that cannot carry @Inject themselves - the database, expect classes and plain wrappers */
@BindingContainer
@ContributesTo(AppScope::class)
object DataBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideDriver(driverFactory: DatabaseDriverFactory): SqlDriver = driverFactory.createDriver()

    @Provides
    @SingleIn(AppScope::class)
    fun provideDatabase(driver: SqlDriver): AppDatabase = createAppDatabase(driver)

    @Provides
    @Suppress("LongParameterList")
    fun provideCodexRepositories(
        partyRepository: PartyRepository,
        npcRepository: NpcRepository,
        questRepository: QuestRepository,
        locationRepository: LocationRepository,
        speciesRepository: SpeciesRepository,
        itemRepository: ItemRepository,
        npcMerge: NpcMergeRepository,
        recordEdits: RecordEditRepository,
    ): CodexRepositories =
        CodexRepositories(
            partyRepository,
            npcRepository,
            questRepository,
            locationRepository,
            speciesRepository,
            itemRepository,
            npcMerge,
            recordEdits,
        )

    @Provides
    fun provideUpdatePolicy(): UpdatePolicy = UpdatePolicy()

    // stub until the Firebase source lands in data/remote, null keeps the update row hidden
    @Provides
    @SingleIn(AppScope::class)
    fun provideLatestVersionSource(): LatestVersionSource =
        object : LatestVersionSource {
            override suspend fun latest() = null
        }

    @Provides
    @SingleIn(AppScope::class)
    fun provideAuthRepository(remoteFactory: RemoteFactory): AuthRepository = remoteFactory.auth()

    @Provides
    @SingleIn(AppScope::class)
    fun provideEntitlementSource(remoteFactory: RemoteFactory): RemoteEntitlementSource = remoteFactory.entitlements()

    @Provides
    @SingleIn(AppScope::class)
    fun provideRecordStore(remoteFactory: RemoteFactory): RemoteRecordStore = remoteFactory.records()

    @Provides
    @SingleIn(AppScope::class)
    fun provideRoomSource(remoteFactory: RemoteFactory): RemoteRoomSource = remoteFactory.rooms()

    @Provides
    @SingleIn(AppScope::class)
    fun provideImageCompressor(): ImageCompressor = ImageCompressor()

    @Provides
    @SingleIn(AppScope::class)
    @AppCoroutineScope
    fun provideAppScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
