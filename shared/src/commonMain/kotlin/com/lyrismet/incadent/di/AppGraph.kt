package com.lyrismet.incadent.di

import com.lyrismet.incadent.core.analytics.AnalyticsTracker
import com.lyrismet.incadent.core.appinfo.AppVersion
import com.lyrismet.incadent.core.file.FileStorage
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.preferences.AppearanceRepository
import com.lyrismet.incadent.core.preferences.LanguageRepository
import com.lyrismet.incadent.core.review.ReviewPrompt
import com.lyrismet.incadent.core.swipehint.SwipeHintReplayController
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteFactory
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.lyrismet.incadent.feature.codex.domain.repository.RecordEditRepository
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.persistence.DatabaseDriverFactory
import com.russhwolf.settings.ObservableSettings
import com.slack.circuit.foundation.Circuit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

/** app-wide Metro graph - the accessors are only what the App composition root reads, features inject the rest */
@DependencyGraph(AppScope::class)
interface AppGraph {
    val circuit: Circuit
    val languageRepository: LanguageRepository
    val appPreferencesRepository: AppPreferencesRepository
    val appearanceRepository: AppearanceRepository
    val campaignRepository: CampaignRepository
    val combatRepository: CombatRepository
    val roomRepository: RoomRepository
    val syncRepository: SyncRepository
    val authRepository: AuthRepository
    val recordEditRepository: RecordEditRepository
    val undoController: UndoController
    val reviewPrompt: ReviewPrompt
    val importSource: ImportSource
    val swipeHintReplayController: SwipeHintReplayController
    val appVersion: AppVersion
    val analytics: AnalyticsTracker

    @DependencyGraph.Factory
    fun interface Factory {
        @Suppress("LongParameterList")
        fun create(
            @Provides settings: ObservableSettings,
            @Provides databaseDriverFactory: DatabaseDriverFactory,
            @Provides fileStorage: FileStorage,
            @Provides appVersion: AppVersion,
            @Provides analytics: AnalyticsTracker,
            @Provides remoteFactory: RemoteFactory,
        ): AppGraph
    }
}
