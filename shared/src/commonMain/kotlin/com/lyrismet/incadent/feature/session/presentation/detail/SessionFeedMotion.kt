package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.withTimeoutOrNull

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
