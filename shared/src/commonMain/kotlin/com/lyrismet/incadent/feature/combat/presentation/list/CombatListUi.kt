package com.lyrismet.incadent.feature.combat.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppLineHeight
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppChevron
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppLoader
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppTitleSubtitle
import com.lyrismet.incadent.core.designsystem.component.AppToast
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.ConfirmationDialog
import com.lyrismet.incadent.core.designsystem.component.EmptyState
import com.lyrismet.incadent.core.designsystem.component.LocalSheetHideThen
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.ScreenHeader
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.floatingBarAnchor
import com.lyrismet.incadent.core.designsystem.component.icons.DieIcon
import com.lyrismet.incadent.core.designsystem.component.liftsFloatingBar
import com.lyrismet.incadent.core.dice.DiceSheetUi
import com.lyrismet.incadent.core.dice.Die
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomCopyScreen
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignHeaderPills
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheets
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatModeBadge
import com.lyrismet.incadent.feature.combat.presentation.summary.OutcomeBadge
import com.slack.circuit.foundation.CircuitContent
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.campaign_switcher_description
import incadent.shared.generated.resources.combat_list_archive_text
import incadent.shared.generated.resources.combat_list_archive_title
import incadent.shared.generated.resources.combat_list_continue
import incadent.shared.generated.resources.combat_list_empty
import incadent.shared.generated.resources.combat_list_prep_overline
import incadent.shared.generated.resources.combat_list_reset
import incadent.shared.generated.resources.combat_list_reset_keep
import incadent.shared.generated.resources.combat_list_reset_text
import incadent.shared.generated.resources.combat_list_reset_title
import incadent.shared.generated.resources.combat_list_start
import incadent.shared.generated.resources.combat_list_title
import incadent.shared.generated.resources.combat_mode_detailed
import incadent.shared.generated.resources.combat_mode_detailed_sub
import incadent.shared.generated.resources.combat_mode_overline
import incadent.shared.generated.resources.combat_mode_simple
import incadent.shared.generated.resources.combat_mode_simple_locked
import incadent.shared.generated.resources.combat_mode_simple_sub
import incadent.shared.generated.resources.combat_mode_title
import incadent.shared.generated.resources.dice_list_button
import org.jetbrains.compose.resources.stringResource

private val GroupLetterSpacing = 0.12.em

@Composable
fun CombatListUi(
    state: CombatListState,
    modifier: Modifier = Modifier,
) {
    // the tab bar already sits above the navigation bar, so the content must not add its inset again
    val contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Scaffold(modifier = modifier, contentWindowInsets = contentWindowInsets) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                CombatListHeader(state)
                if (state.isLoading) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) { AppLoader() }
                } else {
                    if (state.groups.isEmpty()) {
                        EmptyState(text = stringResource(Res.string.combat_list_empty), modifier = Modifier.weight(1f))
                    } else {
                        CombatJournal(state.groups, state.eventSink, modifier = Modifier.weight(1f))
                    }
                    CombatFooterBar(state.footer, state.eventSink)
                }
            }
            AppToast(text = state.toast?.text, modifier = floatingBarAnchor())
        }
    }
    CampaignSheets(state.campaignSheet) { event -> state.eventSink(CombatListEvent.CampaignSheet(event)) }
    state.modeSheet?.let { ModeSheet(it, state.eventSink) }
    state.dice?.let { DiceSheetUi(it) }
    if (state.resetConfirmVisible) {
        ConfirmationDialog(
            title = stringResource(Res.string.combat_list_reset_title),
            text = stringResource(Res.string.combat_list_reset_text),
            onConfirm = { state.eventSink(CombatListEvent.ResetConfirmed) },
            onDismiss = { state.eventSink(CombatListEvent.ResetDismissed) },
            confirmLabel = stringResource(Res.string.combat_list_reset),
            dismissLabel = stringResource(Res.string.combat_list_reset_keep),
        )
    }
}

@Composable
private fun CombatListHeader(state: CombatListState) {
    Column {
        ScreenHeader(
            overline = state.campaignName,
            title = stringResource(Res.string.combat_list_title),
            overlineContent = {
                CampaignHeaderPills(
                    name = state.campaignName,
                    contentDescription = stringResource(Res.string.campaign_switcher_description),
                    roomMark = state.roomMark,
                    onEvent = { state.eventSink(CombatListEvent.CampaignSheet(it)) },
                    muted = state.campaignArchived,
                )
            },
            overlineTrailingContent = {
                AppButton(
                    text = stringResource(Res.string.dice_list_button),
                    onClick = { state.eventSink(CombatListEvent.DiceOpened) },
                    height = 34.dp,
                    leading = { tint -> DieIcon(Die.D20.sides, tint = tint, size = 18.dp) },
                )
            },
        )
        CircuitContent(RoomCopyScreen, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        if (state.campaignArchived && !state.roomCopy) {
            ArchiveNote(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        }
    }
}

@Composable
private fun CombatJournal(
    groups: List<CombatGroupItem>,
    onEvent: (CombatListEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 20.dp),
    ) {
        groups.forEach { group ->
            item(key = group.label) {
                SectionOverline(
                    text = group.label,
                    color = AppPalette.TextTertiary,
                    letterSpacing = GroupLetterSpacing,
                    fontSize = AppFontSize.TinyPlus,
                    modifier = Modifier.padding(start = 4.dp, top = 10.dp, end = 4.dp, bottom = 4.dp),
                )
            }
            items(
                group.rows,
                key = { it.id },
            ) { row ->
                CombatRow(row, if (row.outcome == null) null else ({ onEvent(CombatListEvent.CombatTapped(row.id)) }))
            }
        }
    }
}

@Composable
private fun CombatRow(
    row: CombatRowItem,
    onClick: (() -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        AppDivider(color = AppPalette.RowDivider)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 60.dp)
                    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                    .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CombatModeBadge(row.mode)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.title,
                    style =
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = AppFontSize.MediumPlus,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = AppLineHeight.Row,
                        ),
                    color = AppPalette.TextPrimary,
                )
                Text(
                    text = row.meta,
                    style =
                        MaterialTheme.typography.bodySmall.copy(
                            fontSize = AppFontSize.Small,
                            lineHeight = AppLineHeight.Row,
                        ),
                    color = AppPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            row.outcome?.let { OutcomeBadge(it) }
        }
    }
}

@Composable
private fun CombatFooterBar(
    footer: CombatFooter,
    onEvent: (CombatListEvent) -> Unit,
) {
    if (footer == CombatFooter.Hidden) return
    Column(modifier = Modifier.fillMaxWidth().liftsFloatingBar().background(AppPalette.SurfaceFooter)) {
        AppDivider(color = AppPalette.BorderSubtle)
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (footer) {
                CombatFooter.Hidden -> Unit
                is CombatFooter.Start -> {
                    Text(
                        text = footer.target,
                        style =
                            MaterialTheme.typography.bodySmall.copy(
                                fontSize = AppFontSize.Small,
                                lineHeight = AppLineHeight.Row,
                            ),
                        color = AppPalette.TextSecondary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    FooterButton(stringResource(Res.string.combat_list_start)) { onEvent(CombatListEvent.StartClicked) }
                }
                is CombatFooter.Prepared -> PreparedFooter(footer.summary, onEvent)
            }
        }
    }
}

/** the abandoned preparation: what is picked so far, a reset and the way back in */
@Composable
private fun ColumnScope.PreparedFooter(
    summary: String,
    onEvent: (CombatListEvent) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(Res.string.combat_list_prep_overline),
            style = AppText.fieldOverline.copy(fontSize = AppFontSize.TinyPlus, fontWeight = FontWeight.Bold),
            color = AppPalette.MaroonBright,
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.SmallPlus),
            color = AppPalette.TextDescription,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(Res.string.combat_list_reset),
            color = AppPalette.TextSecondary,
            fontSize = AppFontSize.SmallPlus,
            fontWeight = FontWeight.SemiBold,
            modifier =
                Modifier
                    .defaultMinSize(minHeight = 28.dp)
                    .clickable { onEvent(CombatListEvent.ResetClicked) }
                    .padding(horizontal = 4.dp),
        )
    }
    FooterButton(stringResource(Res.string.combat_list_continue)) { onEvent(CombatListEvent.ContinueClicked) }
}

@Composable
private fun FooterButton(
    text: String,
    onClick: () -> Unit,
) {
    AppButton(
        text = text,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = ButtonVariant.Solid,
        size = ButtonSize.Primary,
    )
}

/** "Какой бой?" - the simple fight goes straight in, the detailed one to the preparation */
@Composable
private fun ModeSheet(
    sheet: CombatModeSheet,
    onEvent: (CombatListEvent) -> Unit,
) {
    val close = { onEvent(CombatListEvent.ModeSheetDismissed) }
    AppBottomSheet(onDismissRequest = close) {
        val hideThen = LocalSheetHideThen.current
        AppSheetColumn(
            header = {
                AppSheetHeader(
                    title = stringResource(Res.string.combat_mode_title),
                    onClose = close,
                    overline = stringResource(Res.string.combat_mode_overline),
                )
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ModeOption(
                    mode = CombatMode.SIMPLE,
                    title = stringResource(Res.string.combat_mode_simple),
                    subtitle =
                        stringResource(
                            if (sheet.simpleEnabled) {
                                Res.string.combat_mode_simple_sub
                            } else {
                                Res.string.combat_mode_simple_locked
                            },
                        ),
                    onClick =
                        {
                            hideThen {
                                onEvent(
                                    CombatListEvent.ModeChosen(CombatMode.SIMPLE),
                                )
                            }
                        }.takeIf { sheet.simpleEnabled },
                )
                ModeOption(
                    mode = CombatMode.DETAILED,
                    title = stringResource(Res.string.combat_mode_detailed),
                    subtitle = stringResource(Res.string.combat_mode_detailed_sub),
                    onClick = { hideThen { onEvent(CombatListEvent.ModeChosen(CombatMode.DETAILED)) } },
                )
            }
        }
    }
}

private const val LOCKED_ALPHA = 0.55f

/** one kind of fight as a card, none stands out, a locked one faded and without the chevron */
@Composable
private fun ModeOption(
    mode: CombatMode,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .appCard(
                    shape = AppShapes.Card,
                    background = AppPalette.Background,
                    border = AppPalette.BorderSubtle,
                    onClick = onClick,
                ).padding(horizontal = 14.dp, vertical = 12.dp)
                .alpha(if (onClick == null) LOCKED_ALPHA else 1f),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CombatModeBadge(mode)
        AppTitleSubtitle(
            title,
            subtitle,
            Modifier.weight(1f),
            maxLines = 3,
        )
        if (onClick != null) AppChevron()
    }
}

@Composable
private fun ArchiveNote(modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .appCard(
                    shape = AppShapes.Card,
                    background = AppPalette.Parchment.copy(alpha = 0.07f),
                    border = AppPalette.Parchment.copy(alpha = 0.32f),
                ).padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        SectionOverline(
            text = stringResource(Res.string.combat_list_archive_title),
            color = AppPalette.Parchment,
            style = OverlineStyle.Field,
        )
        Text(
            text = stringResource(Res.string.combat_list_archive_text),
            color = AppPalette.TextMuted,
            fontSize = AppFontSize.SmallPlus,
            lineHeight = AppLineHeight.Row,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
