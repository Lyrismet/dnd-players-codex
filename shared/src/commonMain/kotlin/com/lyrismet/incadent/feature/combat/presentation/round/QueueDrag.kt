package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** the order of the queue while a row is dragged, held after the drop until the saved order arrives */
internal class QueueDrag {
    var draggedId by mutableStateOf<Long?>(null)
        private set
    var rows: List<RoundRow> = emptyList()
    private var order by mutableStateOf<List<Long>>(emptyList())
    private var movedId by mutableStateOf<Long?>(null)
    private var startOrder = emptyList<Long>()
    private var limit = 0

    /** the rows in the order they are shown, numbered by the place they stand on while one is held or settling */
    fun shown(shownRows: List<RoundRow>): List<RoundRow> {
        if (order.isEmpty() || order.toSet() != shownRows.map { it.id }.toSet()) return shownRows
        val byId = shownRows.associateBy { it.id }
        return order.mapIndexed { index, id ->
            val row = checkNotNull(byId[id])
            val pending = row.pending && id != movedId
            row.copy(badge = if (pending) "?${index + 1}" else (index + 1).toString(), pending = pending)
        }
    }

    fun start(id: Long) {
        startOrder = rows.map { it.id }
        order = startOrder
        movedId = id
        draggedId = id
        limit = rows.count { !it.pending && it.id != id }
    }

    /** the held row went over another one, the named ones are its limit */
    fun move(
        from: Int,
        to: Int,
    ) {
        val id = draggedId ?: return
        val at = order.indexOf(id)
        val target = to.coerceIn(0, limit)
        if (at < 0 || at != from.coerceIn(0, order.lastIndex) || target == at) return
        order = order.toMutableList().apply { add(target, removeAt(at)) }
    }

    /** the row is let go, a place it did not leave is not sent */
    fun end(onDrop: (id: Long, toIndex: Int) -> Unit) {
        val id = draggedId ?: return
        if (order == startOrder) return cancel()
        draggedId = null
        onDrop(id, order.indexOf(id))
    }

    fun cancel() {
        draggedId = null
        order = emptyList()
        movedId = null
    }

    /** the saved order is the shown one so the drag is over */
    fun settle(rowIds: List<Long>) {
        if (draggedId == null && order.isNotEmpty() && order == rowIds) cancel()
    }

    val settling: Boolean get() = draggedId == null && order.isNotEmpty()
}

internal const val HEADER_ITEMS = 1

/** the scrolling of the queue: the pinned header, the mover and a row put at the top under the header */
internal class QueueScroll(
    private val listState: LazyListState,
) {
    var headerHeight by mutableIntStateOf(0)
    var scrolledAt by mutableStateOf<Pair<Int, Int>?>(null)

    suspend fun toRow(index: Int) = listState.animateScrollToItem(HEADER_ITEMS + index, -headerHeight)

    /** the place a drag began at, to put the list back there when a drop throws it to the top */
    fun note() {
        scrolledAt = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
    }

    suspend fun restore() {
        val before = scrolledAt ?: return
        if (listState.firstVisibleItemIndex == 0 &&
            before.first > 0
        ) {
            listState.scrollToItem(before.first, before.second)
        }
        scrolledAt = null
    }
}

/** the mover stands at the top at every change of the turn and at every tap on its name in the turn card */
@Composable
internal fun keepQueueScroll(
    state: CombatRoundState,
    listState: LazyListState,
    drag: QueueDrag,
    focusTick: Int,
): QueueScroll {
    val scroll = remember(listState) { QueueScroll(listState) }
    val current = state.rows.indexOfFirst { it.current }
    LaunchedEffect(state.rows.getOrNull(current)?.id, state.round, state.queueEditing, focusTick, scroll.headerHeight) {
        // the header reports its height after the first layout, scrolling before that puts the row under it
        val ready = scroll.headerHeight > 0 && !state.queueEditing && !drag.settling
        if (current >= 0 && ready) scroll.toRow(current)
    }
    LaunchedEffect(drag.draggedId, drag.settling) {
        if (drag.draggedId == null && !drag.settling) scroll.restore()
    }
    return scroll
}
