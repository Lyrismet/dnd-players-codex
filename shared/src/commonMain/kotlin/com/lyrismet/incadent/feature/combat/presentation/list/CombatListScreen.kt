package com.lyrismet.incadent.feature.combat.presentation.list

import com.lyrismet.incadent.core.dice.DiceSheetState
import com.lyrismet.incadent.core.toast.ToastMessage
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import com.lyrismet.incadent.feature.campaign.presentation.sheet.RoomMark
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

@Serializable
data object CombatListScreen : Screen

data class CombatListState(
    // the fights have not arrived yet, or one is on and the tab is about to open it
    val isLoading: Boolean = true,
    val campaignName: String = "",
    // the mark of a shared campaign, null for a campaign of this device only
    val roomMark: RoomMark? = null,
    val campaignId: String? = null,
    // a finished campaign is read-only - no new combat, and the banner offers to resume it
    val campaignArchived: Boolean = false,
    // the read-only copy of a deleted room has its own notice instead of the archive one
    val roomCopy: Boolean = false,
    val campaignSheet: CampaignSheetState = CampaignSheetState.Hidden,
    val groups: List<CombatGroupItem> = emptyList(),
    val footer: CombatFooter = CombatFooter.Hidden,
    val resetConfirmVisible: Boolean = false,
    // "Какой бой?" is open, the simple fight needs the player's own character
    val modeSheet: CombatModeSheet? = null,
    val toast: ToastMessage? = null,
    val dice: DiceSheetState? = null,
    val eventSink: (CombatListEvent) -> Unit = {},
) : CircuitUiState

/** the finished combats of one session under its "СЕССИЯ XIII · ТИТУЛ" heading */
data class CombatGroupItem(
    val label: String,
    val rows: List<CombatRowItem>,
)

/** [title] is the foes of a detailed fight and the character of a simple one, which has no outcome */
data class CombatRowItem(
    val id: Long,
    val title: String,
    val meta: String,
    val outcome: CombatOutcome?,
    val mode: CombatMode,
)

data class CombatModeSheet(
    val simpleEnabled: Boolean,
)

/** what the bar over the tab bar offers */
sealed interface CombatFooter {
    data object Hidden : CombatFooter

    data class Start(
        val target: String,
    ) : CombatFooter

    data class Prepared(
        val summary: String,
    ) : CombatFooter
}

sealed interface CombatListEvent : CircuitUiEvent {
    data class CombatTapped(
        val id: Long,
    ) : CombatListEvent

    data object StartClicked : CombatListEvent

    data object ContinueClicked : CombatListEvent

    data class ModeChosen(
        val mode: CombatMode,
    ) : CombatListEvent

    data object ModeSheetDismissed : CombatListEvent

    data object ResetClicked : CombatListEvent

    data object ResetConfirmed : CombatListEvent

    data object ResetDismissed : CombatListEvent

    data object DiceOpened : CombatListEvent

    data class CampaignSheet(
        val event: CampaignSheetEvent,
    ) : CombatListEvent
}
