package com.lyrismet.incadent.feature.campaign.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.core.analytics.AnalyticsEvent
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.analytics.action
import com.lyrismet.incadent.core.errors.rememberGuardedScope
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.language.LanguageSheetController
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.LanguageRepository
import com.lyrismet.incadent.core.toast.autoDismiss
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.ExampleCampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.sheet.rememberCampaignSheetHost
import com.slack.circuit.runtime.presenter.Presenter
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.error_action_failed
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/** loads what an app without an open campaign shows */
class CampaignLibraryPresenter(
    private val campaignRepository: CampaignRepository,
    private val languageRepository: LanguageRepository,
    private val importSource: ImportSource,
    private val exampleCampaignRepository: ExampleCampaignRepository,
) : Presenter<CampaignLibraryScreenState> {
    @Composable
    override fun present(): CampaignLibraryScreenState {
        val analytics = LocalAnalyticsTracker.current
        val toast = remember { mutableStateOf<String?>(null) }
        toast.autoDismiss()
        val host = rememberCampaignSheetHost(campaignRepository, importSource) { text -> toast.value = text }
        val language by languageRepository.observeLanguage().collectAsState(initial = AppLanguage.RUSSIAN)
        val languageSheet = remember { LanguageSheetController(languageRepository) }
        var firstEntry by rememberSaveable {
            mutableStateOf(FirstEntryStep.LANGUAGE.takeIf { exampleCampaignRepository.isOffered() })
        }
        val failedText = stringResource(Res.string.error_action_failed)
        val scope = rememberGuardedScope { toast.value = failedText }
        return CampaignLibraryScreenState(
            library = host.library,
            firstEntry = firstEntry.takeIf { host.library.isEmpty },
            isOnboarding = host.library.isEmpty,
            sheet = host.sheet,
            toast = toast.value,
            language = language,
            languageSheetOpen = languageSheet.isOpen.value,
        ) { event ->
            analytics.action("CampaignLibrary", event)
            when (event) {
                is CampaignLibraryEvent.FirstEntryStepRequested -> firstEntry = event.step
                CampaignLibraryEvent.ExampleRequested ->
                    scope.launch {
                        // the opened campaign takes this screen away in the middle of it
                        withContext(NonCancellable) {
                            exampleCampaignRepository.open()
                            analytics.track(AnalyticsEvent.ExampleOpened)
                        }
                    }
                CampaignLibraryEvent.ExampleSkipped -> {
                    exampleCampaignRepository.decline()
                    firstEntry = null
                }
                is CampaignLibraryEvent.CampaignSheet -> host.onEvent(event.event)
                is CampaignLibraryEvent.LanguageSheet -> languageSheet.onEvent(event.event)
            }
        }
    }
}
