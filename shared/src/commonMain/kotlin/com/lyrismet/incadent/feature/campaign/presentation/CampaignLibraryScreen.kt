package com.lyrismet.incadent.feature.campaign.presentation

import com.lyrismet.incadent.core.language.LanguageSheetEvent
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignLibraryState
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** shown instead of the tabs while no campaign is open - the first launch and the day every campaign is finished */
@Serializable
data object CampaignLibraryScreen : Screen

data class CampaignLibraryScreenState(
    val library: CampaignLibraryState = CampaignLibraryState(),
    // the step before everything else on a new device, null once the example was opened or skipped
    val firstEntry: FirstEntryStep? = null,
    // no campaigns at all get the short intro instead of an empty list
    val isOnboarding: Boolean = false,
    val sheet: CampaignSheetState = CampaignSheetState.Hidden,
    val toast: String? = null,
    val language: AppLanguage = AppLanguage.RUSSIAN,
    val languageSheetOpen: Boolean = false,
    val eventSink: (CampaignLibraryEvent) -> Unit = {},
) : CircuitUiState

enum class FirstEntryStep { LANGUAGE, EXAMPLE }

sealed interface CampaignLibraryEvent : CircuitUiEvent {
    data class FirstEntryStepRequested(
        val step: FirstEntryStep,
    ) : CampaignLibraryEvent

    data object ExampleRequested : CampaignLibraryEvent

    data object ExampleSkipped : CampaignLibraryEvent

    data class CampaignSheet(
        val event: CampaignSheetEvent,
    ) : CampaignLibraryEvent

    data class LanguageSheet(
        val event: LanguageSheetEvent,
    ) : CampaignLibraryEvent
}
