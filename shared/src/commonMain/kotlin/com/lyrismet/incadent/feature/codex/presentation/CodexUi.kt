package com.lyrismet.incadent.feature.codex.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppLoader
import com.lyrismet.incadent.core.designsystem.component.AppSearchField
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.ConfirmationDialog
import com.lyrismet.incadent.core.designsystem.component.ScreenHeader
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import com.lyrismet.incadent.core.designsystem.component.SwipeHintBanner
import com.lyrismet.incadent.core.designsystem.component.floatingBarAnchor
import com.lyrismet.incadent.core.designsystem.component.rememberSwipeHintPlayback
import com.lyrismet.incadent.core.navigation.AppTab
import com.lyrismet.incadent.core.navigation.LocalTabSwitcher
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomCopyScreen
import com.lyrismet.incadent.feature.campaign.presentation.sheet.RoomMark
import com.lyrismet.incadent.feature.campaign.presentation.sheet.RoomPill
import com.lyrismet.incadent.feature.codex.presentation.form.CodexEntryFormSheet
import com.lyrismet.incadent.feature.codex.presentation.item.ItemEvent
import com.lyrismet.incadent.feature.codex.presentation.party.PlayerCharacterPickSheet
import com.lyrismet.incadent.feature.codex.presentation.quickedit.EntityCardSheet
import com.lyrismet.incadent.feature.codex.presentation.quickedit.asSheet
import com.lyrismet.incadent.feature.codex.presentation.summary.EntityLoadingSheet
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySheetEvent
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySummaryItem
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySummarySheetActions
import com.lyrismet.incadent.feature.codex.presentation.summary.entitySheetActions
import com.slack.circuit.foundation.CircuitContent
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.codex_add_entry_button
import incadent.shared.generated.resources.codex_delete_warning_cancel
import incadent.shared.generated.resources.codex_delete_warning_confirm
import incadent.shared.generated.resources.codex_delete_warning_text
import incadent.shared.generated.resources.codex_delete_warning_title
import incadent.shared.generated.resources.codex_filter_all
import incadent.shared.generated.resources.codex_overline
import incadent.shared.generated.resources.codex_search_placeholder
import incadent.shared.generated.resources.codex_tab_location
import incadent.shared.generated.resources.codex_tab_npc
import incadent.shared.generated.resources.codex_tab_party
import incadent.shared.generated.resources.codex_tab_quest
import incadent.shared.generated.resources.codex_title
import incadent.shared.generated.resources.mention_count_in_sessions
import incadent.shared.generated.resources.mention_count_mentions
import incadent.shared.generated.resources.swipe_hint_codex_quick_subtitle
import incadent.shared.generated.resources.swipe_hint_delete_only_title
import incadent.shared.generated.resources.swipe_hint_dismiss
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CodexUi(
    state: CodexState,
    modifier: Modifier = Modifier,
) {
    val tabItems = codexTabItems(state)
    val swipeHint = rememberSwipeHintPlayback(state.swipeHintTarget)

    // the tab bar already sits above the navigation bar, so this scaffold must not reserve it again
    val contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Scaffold(modifier = modifier, contentWindowInsets = contentWindowInsets) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                ScreenHeader(
                    overline = stringResource(Res.string.codex_overline),
                    title = stringResource(Res.string.codex_title),
                    // a shared campaign has its room mark after the overline
                    overlineContent = state.roomMark?.let { { CodexOverline(it, state.eventSink) } },
                    overlineTrailingContent = {
                        if (!state.readOnly) {
                            AppButton(
                                text = stringResource(Res.string.codex_add_entry_button),
                                onClick = { state.eventSink(CodexEvent.AddEntryClicked) },
                            )
                        }
                    },
                )
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    CircuitContent(
                        RoomCopyScreen,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                    )
                    AppSearchField(
                        query = state.searchQuery,
                        onQueryChange = { state.eventSink(CodexEvent.SearchQueryChanged(it)) },
                        placeholder = stringResource(Res.string.codex_search_placeholder),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    AppSegmentedTabs(
                        tabs = tabItems,
                        selected = state.activeTab,
                        onSelect = { state.eventSink(CodexEvent.TabSelected(it)) },
                        modifier = Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp),
                        labelStyle = MaterialTheme.typography.labelLarge.copy(fontSize = AppFontSize.Small),
                        itemHeight = 36.dp,
                        itemSpacing = 2.dp,
                    )
                    CodexListChoices(state)
                }
                Box(modifier = Modifier.weight(1f)) {
                    CodexListArea(state) { swipeHint.peekOffsetPx }
                }
            }
            SwipeHintBanner(
                visible = swipeHint.bannerVisible,
                title = stringResource(Res.string.swipe_hint_delete_only_title),
                subtitle = stringResource(Res.string.swipe_hint_codex_quick_subtitle),
                dismissLabel = stringResource(Res.string.swipe_hint_dismiss),
                onDismiss = swipeHint::dismiss,
                modifier = floatingBarAnchor(),
            )
        }
    }

    state.deleteWarning?.let { CodexDeleteWarningDialog(it, state.eventSink) }

    CodexActiveSheet(state)
    CodexItemSheets(state)
}

// inside the overline, anything placed after it would get no width
@Composable
private fun CodexOverline(
    mark: RoomMark,
    onEvent: (CodexEvent) -> Unit,
) {
    SectionOverline(
        text = stringResource(Res.string.codex_overline),
        inlineContent = {
            RoomPill(mark, { onEvent(CodexEvent.RoomClicked) }, Modifier.padding(start = 8.dp))
        },
    )
}

@Composable
private fun CodexActiveSheet(state: CodexState) {
    val switchTab = LocalTabSwitcher.current
    state.playerPick?.let { pick ->
        PlayerCharacterPickSheet(
            state = pick,
            onPick = { state.eventSink(CodexEvent.PlayerPicked(it)) },
            onCreate = {
                state.eventSink(CodexEvent.PlayerCreated(it))
                switchTab(AppTab.ME)
            },
            onDismiss = { state.eventSink(CodexEvent.PlayerPickDismissed) },
        )
    }
    when (val sheet = state.activeSheet) {
        is CodexSheet.EntryForm ->
            CodexEntryFormSheet(sheet.form, state.toast?.text) { state.eventSink(CodexEvent.EntryForm(it)) }
        is CodexSheet.EntityView -> CodexEntitySheet(state, sheet.entity)
        CodexSheet.EntityLoading ->
            EntityLoadingSheet(onDismiss = {
                state.eventSink(
                    CodexEvent.EntitySheet(EntitySheetEvent.Dismissed),
                )
            })
        null -> Unit
    }
}

@Composable
private fun CodexActiveList(
    state: CodexState,
    hintPeekOffsetPx: () -> Float,
) {
    when (state.activeTab) {
        CodexTab.ALL -> CodexAllList(state = state, hintPeekOffsetPx = hintPeekOffsetPx)
        CodexTab.PARTY -> CodexPartyList(state = state, hintPeekOffsetPx = hintPeekOffsetPx)
        CodexTab.NPC -> CodexNpcList(state = state, hintPeekOffsetPx = hintPeekOffsetPx)
        CodexTab.QUEST -> CodexQuestList(state = state, hintPeekOffsetPx = hintPeekOffsetPx)
        CodexTab.LOCATION -> CodexLocationList(state = state, hintPeekOffsetPx = hintPeekOffsetPx)
    }
}

// the tab's list, or its empty state - a tab with no hits shows the other tabs' matches under a hint
@Composable
private fun CodexListArea(
    state: CodexState,
    hintPeekOffsetPx: () -> Float,
) {
    when {
        state.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { AppLoader() }
        state.showsSpecies -> CodexSpeciesList(state)
        state.showsItems -> CodexItemsList(state)
        else -> CodexEmptyAwareList(state, hintPeekOffsetPx)
    }
}

@Composable
private fun CodexEmptyAwareList(
    state: CodexState,
    hintPeekOffsetPx: () -> Float,
) {
    when (val empty = state.emptyState) {
        CodexEmptyState.Hidden -> CodexActiveList(state, hintPeekOffsetPx)
        is CodexEmptyState.OtherSections ->
            CodexAllList(
                state = state,
                hintPeekOffsetPx = hintPeekOffsetPx,
                header = { CodexOtherSectionsHint(empty, state.eventSink) },
            )
        else -> CodexEmptyView(state)
    }
}

@Composable
private fun CodexEntitySheet(
    state: CodexState,
    entity: EntitySummaryItem,
) {
    EntityCardSheet(
        item = entity,
        actions = entitySheetActions(state),
        quick = state.quick,
        onQuickEvent = { state.eventSink(CodexEvent.QuickEdit(it)) },
        onDismiss = { state.eventSink(CodexEvent.EntitySheet(EntitySheetEvent.Dismissed)) },
    )
}

private fun entitySheetActions(state: CodexState): EntitySummarySheetActions =
    entitySheetActions(
        partyPresence = true,
        speciesVulnerabilityEdit = !state.readOnly,
        npcVulnerabilityEdit = !state.readOnly,
        // the swipe stays the quick way, an archived campaign has nothing to delete
        onDeleteClicked =
            if (state.readOnly) {
                null
            } else {
                { ref ->
                    state.eventSink(CodexEvent.EntityDeleteRequested(ref))
                }
            },
        itemEdit = !state.readOnly,
        onItemEditClicked = { ref ->
            state.eventSink(CodexEvent.EntitySheet(EntitySheetEvent.Dismissed))
            state.eventSink(CodexEvent.Items(ItemEvent.Opened(ref.id)))
        },
        linkOffers = state.linkOffers,
        quickEdit = state.quick.asSheet { state.eventSink(CodexEvent.QuickEdit(it)) },
    ) { state.eventSink(CodexEvent.EntitySheet(it)) }

@Composable
private fun codexTabItems(state: CodexState): List<SegmentedTab<CodexTab>> =
    listOf(
        SegmentedTab(
            CodexTab.ALL,
            stringResource(Res.string.codex_filter_all),
            with(state.tabCounts) { party + npc + species + quest + location },
        ),
        SegmentedTab(CodexTab.PARTY, stringResource(Res.string.codex_tab_party), state.tabCounts.party),
        SegmentedTab(CodexTab.NPC, stringResource(Res.string.codex_tab_npc), state.tabCounts.npc),
        SegmentedTab(CodexTab.QUEST, stringResource(Res.string.codex_tab_quest), state.tabCounts.quest),
        SegmentedTab(CodexTab.LOCATION, stringResource(Res.string.codex_tab_location), state.tabCounts.location),
    )

// the record is still mentioned by notes - those mentions stay in the text as "?" tags, and Undo brings the record back
@Composable
private fun CodexDeleteWarningDialog(
    warning: CodexDeleteWarning,
    eventSink: (CodexEvent) -> Unit,
) {
    val mentions = pluralStringResource(Res.plurals.mention_count_mentions, warning.notes, warning.notes)
    val sessions = pluralStringResource(Res.plurals.mention_count_in_sessions, warning.sessions, warning.sessions)
    ConfirmationDialog(
        title = stringResource(Res.string.codex_delete_warning_title, warning.name),
        text = stringResource(Res.string.codex_delete_warning_text, mentions, sessions),
        onConfirm = { eventSink(CodexEvent.EntityDeleteConfirmed) },
        onDismiss = { eventSink(CodexEvent.EntityDeleteCancelled) },
        confirmLabel = stringResource(Res.string.codex_delete_warning_confirm),
        dismissLabel = stringResource(Res.string.codex_delete_warning_cancel),
    )
}
