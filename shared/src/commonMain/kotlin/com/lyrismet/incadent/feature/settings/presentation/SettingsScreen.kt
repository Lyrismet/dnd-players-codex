package com.lyrismet.incadent.feature.settings.presentation

import com.lyrismet.incadent.core.appinfo.UpdateStatus
import com.lyrismet.incadent.core.language.LanguageSheetEvent
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.CloudCopy
import com.lyrismet.incadent.core.preferences.MagicColor
import com.lyrismet.incadent.core.preferences.MentionStyle
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountEvent
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountSheet
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountState
import com.lyrismet.incadent.feature.campaign.presentation.account.SignOutFacts
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import com.lyrismet.incadent.feature.phrases.presentation.PhraseSheetEvent
import com.lyrismet.incadent.feature.phrases.presentation.PhraseSheetState
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

@Serializable
data object SettingsScreen : Screen

data class SettingsState(
    val language: AppLanguage,
    val languageSheetOpen: Boolean,
    val numbering: SessionNumbering,
    val mentionStyle: MentionStyle,
    val accent: AccentColor = AccentColor.GOLD,
    // the swatch picked in the open accent sheet, null while it is closed
    val accentSheet: AccentColor? = null,
    val magic: MagicColor = MagicColor.ARCANA,
    // the swatch picked in the open magic colour sheet, null while it is closed
    val magicSheet: MagicColor? = null,
    val followPartyLevel: Boolean,
    val campaignName: String,
    val campaignSheet: CampaignSheetState,
    val version: String,
    val updateStatus: UpdateStatus = UpdateStatus.Unknown,
    val toast: String?,
    val pinnedPhraseCount: Int,
    val frequentPhraseCount: Int,
    val phraseSheet: PhraseSheetState?,
    val canUndoImport: Boolean = false,
    val undoImportPrompt: Boolean = false,
    val account: AccountState = AccountState.Hidden,
    val accountSheet: AccountSheet? = null,
    val signOut: SignOutFacts = SignOutFacts(),
    val cloudCopy: CloudCopy = CloudCopy(),
    val eventSink: (SettingsEvent) -> Unit = {},
) : CircuitUiState

sealed interface SettingsEvent : CircuitUiEvent {
    data object UndoImportRequested : SettingsEvent

    data object UndoImportConfirmed : SettingsEvent

    data object UndoImportDismissed : SettingsEvent

    data class LanguageSheet(
        val event: LanguageSheetEvent,
    ) : SettingsEvent

    data class NumberingSelected(
        val numbering: SessionNumbering,
    ) : SettingsEvent

    data class MentionStyleSelected(
        val style: MentionStyle,
    ) : SettingsEvent

    data object AccentOpened : SettingsEvent

    data class AccentPicked(
        val accent: AccentColor,
    ) : SettingsEvent

    data object AccentApplied : SettingsEvent

    data object AccentDismissed : SettingsEvent

    data object MagicOpened : SettingsEvent

    data class MagicPicked(
        val magic: MagicColor,
    ) : SettingsEvent

    data object MagicApplied : SettingsEvent

    data object MagicDismissed : SettingsEvent

    data class FollowPartyLevelToggled(
        val follow: Boolean,
    ) : SettingsEvent

    data class CloudCopyWithoutPhotosToggled(
        val withoutPhotos: Boolean,
    ) : SettingsEvent

    data object UpdateRequested : SettingsEvent

    data object SwipeHintsShowRequested : SettingsEvent

    data object PhrasesOpened : SettingsEvent

    data class PhraseSheet(
        val event: PhraseSheetEvent,
    ) : SettingsEvent

    data class CampaignSheet(
        val event: CampaignSheetEvent,
    ) : SettingsEvent

    data class Account(
        val event: AccountEvent,
    ) : SettingsEvent
}
