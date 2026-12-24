package com.lyrismet.incadent.core.dice

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.jetbrains.compose.resources.StringResource
import kotlin.random.Random
import kotlin.time.Clock

const val DICE_HISTORY_SIZE = 20

/** the last throws of the whole app, newest first, kept in memory only so a restart starts it empty */
@Inject
@SingleIn(AppScope::class)
class DiceHistory {
    private val state = MutableStateFlow<List<DiceRoll>>(emptyList())
    val rolls: StateFlow<List<DiceRoll>> = state

    /** throws the [pool] and keeps the result, [label] names the check of the sheet it was made for */
    fun roll(
        pool: DicePool,
        label: StringResource? = null,
        random: Random = Random.Default,
        clock: Clock = Clock.System,
    ): DiceRoll = pool.roll(random, clock.now()).copy(label = label).also(::add)

    fun add(roll: DiceRoll) {
        state.update { (listOf(roll) + it).take(DICE_HISTORY_SIZE) }
    }

    fun clear() {
        state.value = emptyList()
    }
}
