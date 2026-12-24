package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import kotlinx.coroutines.withTimeoutOrNull

// with less motion the neighbours of a new note step aside at once
@Composable
@ReadOnlyComposable
internal fun feedItemMotion(): LazyItemScope.() -> Modifier =
    if (LocalReduceMotion.current) {
        { Modifier }
    } else {
        { Modifier.animateItem() }
    }

// jumps to the newest entry, chat-app style, unless another player's note came in while the list was scrolled up
// also falls back here once a highlight clears without ever resolving (e.g. its entry was deleted),
// instead of leaving the list stuck wherever it happened to be when the highlight was requested
@Composable
internal fun FollowNewest(
    listState: LazyListState,
    state: SessionFeedState,
    focusResolved: Boolean,
) {
    // the size before this update, its last row tells whether the list sat at its end
    var shownSize by remember { mutableIntStateOf(0) }
    // the room's people load after the notes and grow every row with its author, so the end is reached again
    LaunchedEffect(state.items.size, state.highlightedEntryId, state.inRoom) {
        val newest = (state.items.lastOrNull() as? SessionFeedItem.Note)?.entry?.id
        val scrolledUp =
            newest in state.remote.added &&
                listState.layoutInfo.visibleItemsInfo.none { it.index >= shownSize - 1 }
        shownSize = state.items.size
        val waiting = state.highlightedEntryId != null || focusResolved
        if (state.items.isNotEmpty() && !waiting && !scrolledUp) {
            listState.animateScrollToItem(state.items.lastIndex)
        }
    }
}

// the keyboard resizes the viewport, so the list is pinned to its end again instead of staying where it was
@Composable
internal fun FollowEndOnResize(
    listState: LazyListState,
    state: SessionFeedState,
    focusResolved: Boolean,
) {
    val followEnd by rememberUpdatedState(
        state.highlightedEntryId == null &&
            !focusResolved &&
            state.selectedEntryId == null &&
            state.writtenEntryId == null,
    )
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.viewportSize.height }.collect {
            val lastIndex = listState.layoutInfo.totalItemsCount - 1
            if (followEnd && lastIndex >= 0) listState.scrollToItem(lastIndex)
        }
    }
}

// a tapped note stays under the finger, [fromTop] also brings back the beginning of a note cut by the top edge
@Composable
internal fun RevealNote(
    listState: LazyListState,
    items: List<SessionFeedItem>,
    noteId: Long?,
    fromTop: Boolean = false,
) {
    LaunchedEffect(noteId) {
        val index = items.indexOfFirst { it is SessionFeedItem.Note && it.entry.id == noteId }
        if (index < 0) return@LaunchedEffect
        val isCut = listState.layoutInfo.visibleItemsInfo.any { it.index == index && it.offset < 0 }
        if (fromTop && isCut) listState.animateScrollToItem(index)
        listState.revealItem(index)
    }
}

// the buttons of a selected note grow it downwards, so the list follows its size until the whole note shows
private suspend fun LazyListState.revealItem(index: Int) {
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) animateScrollToItem(index)
    // the flow never ends on its own, so the follow is bounded and a user drag is left alone
    withTimeoutOrNull(REVEAL_FOLLOW_MILLIS) {
        snapshotFlow { layoutInfo.visibleItemsInfo.firstOrNull { visible -> visible.index == index }?.size }.collect {
            val info = layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { visible -> visible.index == index }
            if (item != null && !isScrollInProgress) {
                val hidden = item.offset + item.size - (info.viewportEndOffset - info.afterContentPadding)
                val room = (item.offset - info.viewportStartOffset).coerceAtLeast(0)
                if (hidden > 0) scrollBy(hidden.coerceAtMost(room).toFloat())
            }
        }
    }
}

private const val REVEAL_FOLLOW_MILLIS = 600L
