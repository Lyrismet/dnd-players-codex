package com.lyrismet.incadent.feature.campaign.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.analytics.action
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.language.LanguageSheetController
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.LanguageRepository
import com.lyrismet.incadent.core.toast.autoDismiss
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomServices
import com.lyrismet.incadent.feature.campaign.presentation.sheet.rememberCampaignSheetHost
import com.slack.circuit.runtime.presenter.Presenter

/** loads the campaign list and hands every tap to the shared campaign sheet flow */
class CampaignLibraryPresenter(
    private val campaignRepository: CampaignRepository,
    private val languageRepository: LanguageRepository,
    private val importSource: ImportSource,
    private val roomServices: RoomServices,
) : Presenter<CampaignLibraryScreenState> {
    @Composable
    override fun present(): CampaignLibraryScreenState {
        val analytics = LocalAnalyticsTracker.current
        val toast = remember { mutableStateOf<String?>(null) }
        toast.autoDismiss()
        val host =
            rememberCampaignSheetHost(campaignRepository, importSource, roomServices) { toast.value = it }
        val language by languageRepository.observeLanguage().collectAsState(initial = AppLanguage.RUSSIAN)
        val languageSheet = remember { LanguageSheetController(languageRepository) }
        return CampaignLibraryScreenState(
            library = host.library,
            isOnboarding = host.library.isEmpty,
            sheet = host.sheet,
            toast = toast.value,
            language = language,
            languageSheetOpen = languageSheet.isOpen.value,
        ) { event ->
            analytics.action("CampaignLibrary", event)
            when (event) {
                is CampaignLibraryEvent.CampaignSheet -> host.onEvent(event.event)
                is CampaignLibraryEvent.LanguageSheet -> languageSheet.onEvent(event.event)
            }
        }
    }
}
