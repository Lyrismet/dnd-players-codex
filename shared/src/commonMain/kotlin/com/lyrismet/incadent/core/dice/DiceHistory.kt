package com.lyrismet.incadent.core.dice

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

const val DICE_HISTORY_SIZE = 20

/** the last throws of the whole app, newest first, kept in memory only so a restart starts it empty */
@Inject
@SingleIn(AppScope::class)
class DiceHistory {
    private val state = MutableStateFlow<List<DiceRoll>>(emptyList())
    val rolls: StateFlow<List<DiceRoll>> = state

    fun add(roll: DiceRoll) {
        state.update { (listOf(roll) + it).take(DICE_HISTORY_SIZE) }
    }

    fun clear() {
        state.value = emptyList()
    }
}
