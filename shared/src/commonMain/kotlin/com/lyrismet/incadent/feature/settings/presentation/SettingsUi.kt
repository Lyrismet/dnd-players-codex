package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.appinfo.UpdateStatus
import com.lyrismet.incadent.core.attribution.SrdAttribution
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppListCard
import com.lyrismet.incadent.core.designsystem.component.AppListRow
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.AppToast
import com.lyrismet.incadent.core.designsystem.component.ConfirmationDialog
import com.lyrismet.incadent.core.designsystem.component.IconBadge
import com.lyrismet.incadent.core.designsystem.component.ListSectionHeader
import com.lyrismet.incadent.core.designsystem.component.ScreenHeader
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import com.lyrismet.incadent.core.designsystem.component.floatingBarAnchor
import com.lyrismet.incadent.core.designsystem.component.icons.AppIcons
import com.lyrismet.incadent.core.language.LanguageRow
import com.lyrismet.incadent.core.language.LanguageSheet
import com.lyrismet.incadent.core.language.LanguageSheetEvent
import com.lyrismet.incadent.core.language.label
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.MentionStyle
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountSheets
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountState
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheets
import com.lyrismet.incadent.feature.campaign.presentation.sheet.rememberImportPicker
import com.lyrismet.incadent.feature.phrases.presentation.PHRASES_ENTRY_VISIBLE
import com.lyrismet.incadent.feature.phrases.presentation.PhraseSnippetsSheet
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.settings_about_update_action
import incadent.shared.generated.resources.settings_about_update_title
import incadent.shared.generated.resources.settings_about_version_title
import incadent.shared.generated.resources.settings_all_campaigns_title
import incadent.shared.generated.resources.settings_campaign_name_title
import incadent.shared.generated.resources.settings_data_undo_import_confirm
import incadent.shared.generated.resources.settings_data_undo_import_text
import incadent.shared.generated.resources.settings_data_undo_import_title
import incadent.shared.generated.resources.settings_hints_desc
import incadent.shared.generated.resources.settings_hints_show
import incadent.shared.generated.resources.settings_hints_title
import incadent.shared.generated.resources.settings_language_desc
import incadent.shared.generated.resources.settings_language_title
import incadent.shared.generated.resources.settings_mention_desc
import incadent.shared.generated.resources.settings_mention_filled
import incadent.shared.generated.resources.settings_mention_title
import incadent.shared.generated.resources.settings_mention_underline
import incadent.shared.generated.resources.settings_numbering_arabic
import incadent.shared.generated.resources.settings_numbering_roman
import incadent.shared.generated.resources.settings_numbering_title
import incadent.shared.generated.resources.settings_phrases_summary_format
import incadent.shared.generated.resources.settings_phrases_title
import incadent.shared.generated.resources.settings_section_about
import incadent.shared.generated.resources.settings_section_app
import incadent.shared.generated.resources.settings_section_campaign
import incadent.shared.generated.resources.settings_section_diary
import incadent.shared.generated.resources.settings_section_general
import incadent.shared.generated.resources.settings_storage_title
import incadent.shared.generated.resources.settings_storage_value
import incadent.shared.generated.resources.settings_title
import org.jetbrains.compose.resources.stringResource

private val ChoiceLabelSerif = TextStyle(fontSize = AppFontSize.Lead, fontWeight = FontWeight.SemiBold)
internal val ChoiceLabelSans = TextStyle(fontSize = AppFontSize.Small, fontWeight = FontWeight.SemiBold)

/** renders the settings screen - every tap goes out through the state's eventSink */
@Suppress("LongMethod")
@Composable
fun SettingsUi(
    state: SettingsState,
    modifier: Modifier = Modifier,
) {
    val sink = state.eventSink
    val pickFile = rememberImportPicker { sink(SettingsEvent.CampaignSheet(it)) }
    Box(modifier = modifier.fillMaxSize()) {
        // the tab bar already sits above the navigation bar, so this scaffold must not reserve it again
        val contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = contentWindowInsets) { contentPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .verticalScroll(rememberScrollState()),
            ) {
                ScreenHeader(
                    overline = stringResource(Res.string.settings_section_app),
                    title = stringResource(Res.string.settings_title),
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlayTogetherSection(state.account) { sink(SettingsEvent.Account(it)) }
                    AppSection(
                        language = state.language,
                        onLanguageClick = { sink(SettingsEvent.LanguageSheet(LanguageSheetEvent.Opened)) },
                        topSpacing = if (state.account is AccountState.Hidden) 0.dp else 12.dp,
                    )
                    AppearanceSection(
                        accent = state.accent,
                        magic = state.magic,
                        onAccentClick = { sink(SettingsEvent.AccentOpened) },
                        onMagicClick = { sink(SettingsEvent.MagicOpened) },
                    )
                    DataSection(
                        onExportClick = { sink(SettingsEvent.CampaignSheet(CampaignSheetEvent.ExportCurrentClicked)) },
                        onImportClick = pickFile,
                        onUndoImportClick = { sink(SettingsEvent.UndoImportRequested) }.takeIf { state.canUndoImport },
                        cloudCopy = state.cloudCopy,
                        onWithoutPhotosToggle = { sink(SettingsEvent.CloudCopyWithoutPhotosToggled(it)) },
                    )
                    DiarySection(
                        numbering = state.numbering,
                        mentionStyle = state.mentionStyle,
                        onNumberingSelect = { sink(SettingsEvent.NumberingSelected(it)) },
                        onMentionStyleSelect = { sink(SettingsEvent.MentionStyleSelected(it)) },
                        phrasesSummary =
                            stringResource(
                                Res.string.settings_phrases_summary_format,
                                state.pinnedPhraseCount,
                                state.frequentPhraseCount,
                            ),
                        onPhrasesClick = { sink(SettingsEvent.PhrasesOpened) },
                        onShowHintsClick = { sink(SettingsEvent.SwipeHintsShowRequested) },
                    )
                    CodexSection(state.followPartyLevel, sink)
                    CampaignSection(
                        name = state.campaignName,
                        onRenameClick = { sink(SettingsEvent.CampaignSheet(CampaignSheetEvent.RenameClicked)) },
                        onAllCampaignsClick = { sink(SettingsEvent.CampaignSheet(CampaignSheetEvent.LibraryOpened)) },
                    )
                    AboutSection(
                        version = state.version,
                        updateAvailable = state.updateStatus is UpdateStatus.Available,
                        onUpdateClick = { state.eventSink(SettingsEvent.UpdateRequested) },
                    )
                }
            }
        }
        AppToast(text = state.toast, modifier = floatingBarAnchor())
    }

    SettingsSheets(state)
    if (state.undoImportPrompt) {
        ConfirmationDialog(
            title = stringResource(Res.string.settings_data_undo_import_title),
            text = stringResource(Res.string.settings_data_undo_import_text),
            onConfirm = { state.eventSink(SettingsEvent.UndoImportConfirmed) },
            onDismiss = { state.eventSink(SettingsEvent.UndoImportDismissed) },
            confirmLabel = stringResource(Res.string.settings_data_undo_import_confirm),
        )
    }
}

@Composable
private fun SettingsSheets(state: SettingsState) {
    val sink = state.eventSink
    state.phraseSheet?.let { sheet ->
        PhraseSnippetsSheet(sheet, onEvent = { event -> sink(SettingsEvent.PhraseSheet(event)) })
    }
    if (state.languageSheetOpen) {
        LanguageSheet(
            selected = state.language,
            onSelect = { sink(SettingsEvent.LanguageSheet(LanguageSheetEvent.Selected(it))) },
            onDismiss = { sink(SettingsEvent.LanguageSheet(LanguageSheetEvent.Dismissed)) },
        )
    }
    state.accentSheet?.let { picked ->
        AccentSheet(
            picked = picked,
            campaignName = state.campaignName,
            onPick = { sink(SettingsEvent.AccentPicked(it)) },
            onApply = { sink(SettingsEvent.AccentApplied) },
            onDismiss = { sink(SettingsEvent.AccentDismissed) },
        )
    }
    state.magicSheet?.let { picked ->
        MagicColorSheet(
            picked = picked,
            onPick = { sink(SettingsEvent.MagicPicked(it)) },
            onApply = { sink(SettingsEvent.MagicApplied) },
            onDismiss = { sink(SettingsEvent.MagicDismissed) },
        )
    }
    CampaignSheets(state.campaignSheet) { sink(SettingsEvent.CampaignSheet(it)) }
    AccountSheets(state.accountSheet, state.account, state.signOut) { sink(SettingsEvent.Account(it)) }
}

@Composable
private fun AppSection(
    language: AppLanguage,
    onLanguageClick: () -> Unit,
    topSpacing: Dp,
) {
    SettingsGroup(overline = stringResource(Res.string.settings_section_general), topSpacing = topSpacing) {
        LanguageRow(
            title = stringResource(Res.string.settings_language_title),
            description = stringResource(Res.string.settings_language_desc),
            current = language.label(),
            onClick = onLanguageClick,
        )
    }
}

@Composable
private fun DiarySection(
    numbering: SessionNumbering,
    mentionStyle: MentionStyle,
    phrasesSummary: String,
    onNumberingSelect: (SessionNumbering) -> Unit,
    onMentionStyleSelect: (MentionStyle) -> Unit,
    onPhrasesClick: () -> Unit,
    onShowHintsClick: () -> Unit,
) {
    SettingsGroup(overline = stringResource(Res.string.settings_section_diary), topSpacing = 12.dp) {
        ChoiceRow(
            title = stringResource(Res.string.settings_numbering_title),
            choices =
                listOf(
                    SegmentedTab(SessionNumbering.ROMAN, stringResource(Res.string.settings_numbering_roman)),
                    SegmentedTab(SessionNumbering.ARABIC, stringResource(Res.string.settings_numbering_arabic)),
                ),
            selected = numbering,
            onSelect = onNumberingSelect,
            labelStyle = ChoiceLabelSerif,
        )
        AppDivider()
        ChoiceRow(
            title = stringResource(Res.string.settings_mention_title),
            description = stringResource(Res.string.settings_mention_desc),
            choices =
                listOf(
                    SegmentedTab(MentionStyle.FILLED, stringResource(Res.string.settings_mention_filled)),
                    SegmentedTab(MentionStyle.UNDERLINE, stringResource(Res.string.settings_mention_underline)),
                ),
            selected = mentionStyle,
            onSelect = onMentionStyleSelect,
            labelStyle = ChoiceLabelSans,
            width = 150.dp,
        )
        AppDivider()
        if (PHRASES_ENTRY_VISIBLE) {
            PhrasesRow(
                title = stringResource(Res.string.settings_phrases_title),
                summary = phrasesSummary,
                onClick = onPhrasesClick,
            )
            AppDivider()
        }
        HintsRow(
            title = stringResource(Res.string.settings_hints_title),
            description = stringResource(Res.string.settings_hints_desc),
            actionLabel = stringResource(Res.string.settings_hints_show),
            onAction = onShowHintsClick,
        )
    }
}

@Composable
private fun CampaignSection(
    name: String,
    onRenameClick: () -> Unit,
    onAllCampaignsClick: () -> Unit,
) {
    SettingsGroup(overline = stringResource(Res.string.settings_section_campaign), topSpacing = 12.dp) {
        CampaignNameRow(name = name, onClick = onRenameClick)
        AppDivider()
        AllCampaignsRow(onClick = onAllCampaignsClick)
        AppDivider()
        InfoRow(
            title = stringResource(Res.string.settings_storage_title),
            value = stringResource(Res.string.settings_storage_value),
        )
    }
}

@Composable
private fun AboutSection(
    version: String,
    updateAvailable: Boolean,
    onUpdateClick: () -> Unit,
) {
    SettingsGroup(overline = stringResource(Res.string.settings_section_about), topSpacing = 12.dp) {
        InfoRow(title = stringResource(Res.string.settings_about_version_title), value = version)
        if (updateAvailable) {
            AppDivider()
            AppListRow(
                title = stringResource(Res.string.settings_about_update_title),
                value = stringResource(Res.string.settings_about_update_action),
                onClick = onUpdateClick,
            )
        }
        AppDivider()
        SrdAttribution()
    }
}

@Composable
internal fun SettingsGroup(
    overline: String,
    topSpacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = topSpacing),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ListSectionHeader(text = overline, fontSize = AppFontSize.Caption)
        AppListCard(content = content)
    }
}

@Composable
internal fun <T> ChoiceRow(
    title: String,
    choices: List<SegmentedTab<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    labelStyle: TextStyle,
    description: String? = null,
    width: Dp = 140.dp,
) {
    AppListRow(title = title, subtitle = description) {
        AppSegmentedTabs(
            tabs = choices,
            selected = selected,
            onSelect = onSelect,
            modifier = Modifier.width(width),
            labelStyle = labelStyle,
            containerShape = AppShapes.Control,
            containerBackground = AppPalette.Background,
            itemShape = AppShapes.Small,
            itemHeight = 30.dp,
        )
    }
}

@Composable
private fun AllCampaignsRow(onClick: () -> Unit) {
    AppListRow(title = stringResource(Res.string.settings_all_campaigns_title), onClick = onClick)
}

@Composable
private fun CampaignNameRow(
    name: String,
    onClick: () -> Unit,
) {
    AppListRow(
        title = stringResource(Res.string.settings_campaign_name_title),
        onClick = onClick,
        chevron = false,
    ) {
        Text(
            text = name,
            modifier = Modifier.widthIn(max = 180.dp),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = AppFontSize.LeadPlus),
            color = AppPalette.GoldBright,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconBadge(
            size = 36.dp,
            shape = AppShapes.Control,
            background = AppPalette.SurfacePopover,
            border = AppPalette.Border,
        ) {
            Icon(
                imageVector = AppIcons.Edit,
                contentDescription = null,
                tint = AppPalette.Gold,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun InfoRow(
    title: String,
    value: String,
) {
    AppListRow(title = title, value = value, valueColor = AppPalette.TextSecondary, valueWeight = FontWeight.Normal)
}
