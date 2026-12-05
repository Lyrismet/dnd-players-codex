package com.lyrismet.incadent.feature.me.presentation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import com.lyrismet.incadent.feature.codex.domain.model.Ability

internal const val CHIPS_KEY = "chips"

internal fun stripKey(ability: Ability): String = "strip-$ability"

/** which strip the pinned ability chips stand over, and how far each ability tile slides to stay under them */
internal class StripTracking(
    private val listState: LazyListState,
    // the abilities of the strips in list order and the list index of the last one
    abilities: List<Ability>,
    lastStrip: Int,
) {
    private val strips = abilities.associateBy { stripKey(it) }

    // the chip of the first strip not hidden under the chips is lit
    val active: State<Ability> =
        derivedStateOf {
            val bottom = chipsBottom()
            val visible = listState.layoutInfo.visibleItemsInfo
            val shown =
                visible.firstNotNullOfOrNull { info -> strips[info.key]?.takeIf { info.offset + info.size > bottom } }
            // none is in view, the list is either above the strips or past all of them
            val past = if (visible.any { it.index >= lastStrip }) abilities.lastOrNull() else abilities.firstOrNull()
            shown ?: past ?: Ability.STRENGTH
        }

    /** the slide of the tile of the strip under [key], never past the end of its card */
    fun pin(
        key: String,
        tileHeight: Int,
        padding: Int,
    ): Int =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }?.let { info ->
            (chipsBottom() - info.offset).coerceIn(0, (info.size - 2 * padding - tileHeight).coerceAtLeast(0))
        } ?: 0

    // where the pinned chips end, a strip that ends above it is hidden under them
    private fun chipsBottom(): Int =
        listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == CHIPS_KEY }
            ?.let { it.offset + it.size } ?: 0
}
