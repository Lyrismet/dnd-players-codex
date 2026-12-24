package com.lyrismet.incadent.feature.settings.presentation

import com.lyrismet.incadent.core.appinfo.AppVersion
import com.lyrismet.incadent.core.appinfo.LatestVersionSource
import com.lyrismet.incadent.core.appinfo.UpdatePolicy
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.preferences.AppearanceRepository
import com.lyrismet.incadent.core.preferences.CloudCopyRepository
import com.lyrismet.incadent.core.preferences.LanguageRepository
import com.lyrismet.incadent.core.swipehint.SwipeHintReplayController
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignExchangeRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomServices
import com.lyrismet.incadent.feature.phrases.domain.repository.PhraseSnippetRepository
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import com.slack.circuit.runtime.CircuitContext
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.runtime.ui.Ui
import com.slack.circuit.runtime.ui.ui
import com.slack.circuit.serialization.CircuitSerializerRegistration
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@Inject
@ContributesIntoSet(AppScope::class)
@Suppress("LongParameterList")
class SettingsPresenterFactory(
    private val languageRepository: LanguageRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val appearanceRepository: AppearanceRepository,
    private val cloudCopyRepository: CloudCopyRepository,
    private val swipeHintReplayController: SwipeHintReplayController,
    private val phraseSnippetRepository: PhraseSnippetRepository,
    private val sessionEntryRepository: SessionEntryRepository,
    private val campaignRepository: CampaignRepository,
    private val importSource: ImportSource,
    private val roomServices: RoomServices,
    private val exchangeRepository: CampaignExchangeRepository,
    private val appVersion: AppVersion,
    private val latestVersionSource: LatestVersionSource,
    private val updatePolicy: UpdatePolicy,
    private val authRepository: AuthRepository,
    private val entitlementRepository: EntitlementRepository,
) : Presenter.Factory {
    override fun create(
        screen: Screen,
        navigator: Navigator,
        context: CircuitContext,
    ): Presenter<*>? =
        when (screen) {
            is SettingsScreen ->
                SettingsPresenter(
                    languageRepository,
                    appPreferencesRepository,
                    appearanceRepository,
                    cloudCopyRepository,
                    swipeHintReplayController,
                    phraseSnippetRepository,
                    sessionEntryRepository,
                    campaignRepository,
                    importSource,
                    roomServices,
                    exchangeRepository,
                    appVersion.name,
                    latestVersionSource,
                    updatePolicy,
                    authRepository,
                    entitlementRepository,
                )
            else -> null
        }
}

@Inject
@ContributesIntoSet(AppScope::class)
class SettingsUiFactory : Ui.Factory {
    override fun create(
        screen: Screen,
        context: CircuitContext,
    ): Ui<*>? =
        when (screen) {
            is SettingsScreen -> ui<SettingsState> { state, modifier -> SettingsUi(state, modifier) }
            else -> null
        }
}

@BindingContainer
@ContributesTo(AppScope::class)
object SettingsScreenBindings {
    @Provides
    @IntoSet
    fun provideSettingsScreenRegistration(): CircuitSerializerRegistration =
        CircuitSerializerRegistration { it.subclass(SettingsScreen::class, SettingsScreen.serializer()) }
}
