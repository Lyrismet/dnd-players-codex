package com.lyrismet.incadent.core.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints

/** how many rows of [heights] stay in [max], once some are left out the line of [more] that says so has to fit too */
internal fun fittingCount(
    heights: List<Int>,
    max: Int,
    more: Int,
): Int {
    if (heights.sum() <= max) return heights.size
    return heights.runningReduce(Int::plus).count { it <= max - more }
}

/**
 * rows one under another, all of them [tightRow] once they do not fit the height. Those that still do not fit give way
 * to one line that tells how many are left out
 */
@Suppress("ContentSlotReused")
@Composable
fun FittingRows(
    count: Int,
    more: @Composable (Int) -> Unit,
    modifier: Modifier = Modifier,
    tightRow: (@Composable (Int) -> Unit)? = null,
    row: @Composable (Int) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val full = List(count) { index -> subcompose(index) { row(index) }.first().measure(loose) }
        val rows =
            if (tightRow == null || full.sumOf { it.height } <= constraints.maxHeight) {
                full
            } else {
                List(count) { index -> subcompose("tight $index") { tightRow(index) }.first().measure(loose) }
            }
        // [more] is composed twice so it keeps no state, its height does not depend on the number
        val moreHeight = subcompose("probe") { more(count) }.first().measure(loose).height
        val shown = fittingCount(rows.map { it.height }, constraints.maxHeight, moreHeight)
        val lines = rows.take(shown).toMutableList()
        if (shown < count) lines += subcompose("more") { more(count - shown) }.first().measure(loose)
        layout(constraints.maxWidth, lines.sumOf { it.height }) {
            var y = 0
            lines.forEach {
                it.place(0, y)
                y += it.height
            }
        }
    }
}
