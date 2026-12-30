package com.lyrismet.incadent.feature.codex.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lyrismet.incadent.core.designsystem.component.SwipeToDeleteRow
import com.lyrismet.incadent.core.tutorial.TutorialStep
import com.lyrismet.incadent.core.tutorial.isTutorialShown
import com.lyrismet.incadent.core.tutorial.tutorialTarget
import com.lyrismet.incadent.feature.codex.presentation.summary.EntityRef
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySheetEvent
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.codex_delete_content_description
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CodexDeletableRow(
    ref: EntityRef,
    eventSink: (CodexEvent) -> Unit,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tutorialStep = TutorialStep.CODEX_SWIPE.takeIf { isFirst }
    SwipeToDeleteRow(
        onDeleteRequest = { eventSink(CodexEvent.EntityDeleteRequested(ref)) },
        modifier = modifier.tutorialTarget(tutorialStep),
        deleteContentDescription = stringResource(Res.string.codex_delete_content_description),
        open = isTutorialShown(tutorialStep),
        content = content,
    )
}

// one row per entity type, shared by its own tab list and the ALL tab so the wiring lives in one place
@Composable
internal fun CodexPartyEntry(
    state: CodexState,
    member: PartyCodexItem,
) {
    val ref = EntityRef.Party(member.id)
    CodexDeletableRow(ref, state.eventSink, isFirst = state.firstRef == ref) {
        PartyCodexCard(item = member, onClick = {
            state.eventSink(CodexEvent.EntitySheet(EntitySheetEvent.EntityClicked(ref)))
        })
    }
}

@Composable
internal fun CodexNpcEntry(
    state: CodexState,
    npc: NpcCodexItem,
) {
    val ref = EntityRef.Npc(npc.id)
    CodexDeletableRow(ref, state.eventSink, isFirst = state.firstRef == ref) {
        NpcCodexCard(item = npc, onClick = {
            state.eventSink(CodexEvent.EntitySheet(EntitySheetEvent.EntityClicked(ref)))
        })
    }
}

@Composable
internal fun CodexQuestEntry(
    state: CodexState,
    quest: QuestCodexItem,
) {
    val ref = EntityRef.Quest(quest.id)
    CodexDeletableRow(ref, state.eventSink, isFirst = state.firstRef == ref) {
        QuestCodexCard(
            item = quest,
            onClick = { state.eventSink(CodexEvent.EntitySheet(EntitySheetEvent.EntityClicked(ref))) },
            onGiverClick = {
                state.eventSink(
                    CodexEvent.EntitySheet(EntitySheetEvent.EntityClicked(EntityRef.Npc(it))),
                )
            },
        )
    }
}

@Composable
internal fun CodexLocationEntry(
    state: CodexState,
    location: LocationCodexItem,
) {
    val ref = EntityRef.Location(location.id)
    CodexDeletableRow(ref, state.eventSink, isFirst = state.firstRef == ref) {
        LocationCodexCard(item = location, onClick = {
            state.eventSink(CodexEvent.EntitySheet(EntitySheetEvent.EntityClicked(ref)))
        })
    }
}
