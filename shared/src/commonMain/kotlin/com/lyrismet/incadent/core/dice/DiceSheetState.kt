package com.lyrismet.incadent.core.dice

enum class DiceTab { ROLL, HISTORY }

/** the open dice sheet a host state carries, null in the host while it is closed */
data class DiceSheetState(
    val tab: DiceTab = DiceTab.ROLL,
    val table: DiceTable = DiceTable(),
    val history: List<DiceHistoryRow> = emptyList(),
    val eventSink: (DiceEvent) -> Unit = {},
)

/** a past throw and how many minutes ago it was */
data class DiceHistoryRow(
    val roll: DiceRoll,
    val minutesAgo: Long,
)

sealed interface DiceEvent {
    data object Closed : DiceEvent

    data class TabSelected(
        val tab: DiceTab,
    ) : DiceEvent

    data class DieStepped(
        val die: Die,
        val delta: Int,
    ) : DiceEvent

    data class BonusStepped(
        val delta: Int,
    ) : DiceEvent

    data object Rolled : DiceEvent

    data object Reset : DiceEvent

    data object HistoryCleared : DiceEvent
}
