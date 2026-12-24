package com.lyrismet.incadent.core.dice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

private val AGE_TICK = 30.seconds

/** the dice sheet a host presenter embeds, [state] is null while the sheet is closed */
class DiceSheet(
    val state: DiceSheetState?,
    val open: () -> Unit,
)

/** keeps the table of the sheet while the host lives, the throws go to the app-wide [history] */
@Composable
fun presentDiceSheet(
    history: DiceHistory,
    random: Random = Random.Default,
    clock: Clock = Clock.System,
): DiceSheet {
    var open by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(DiceTab.ROLL) }
    var table by remember { mutableStateOf(DiceTable()) }
    val rolls by history.rolls.collectAsState()
    // the ages of the history move on while the sheet is open
    val now by produceState(clock.now(), open) {
        while (open) {
            value = clock.now()
            delay(AGE_TICK)
        }
    }
    val state =
        if (!open) {
            null
        } else {
            DiceSheetState(
                tab = tab,
                table = table,
                history = rolls.map { DiceHistoryRow(it, (now - it.at).inWholeMinutes.coerceAtLeast(0)) },
            ) { event ->
                when (event) {
                    DiceEvent.Closed -> open = false
                    is DiceEvent.TabSelected -> tab = event.tab
                    is DiceEvent.DieStepped -> table = table.stepped(event.die, event.delta)
                    is DiceEvent.BonusStepped -> table = table.withBonus(event.delta)
                    DiceEvent.Rolled ->
                        if (!table.pool.isEmpty) {
                            val roll = table.pool.roll(random, clock.now())
                            history.add(roll)
                            table = table.rolled(roll)
                        }
                    DiceEvent.Reset -> table = table.reset()
                    DiceEvent.HistoryCleared -> history.clear()
                }
            }
        }
    return DiceSheet(state) {
        tab = DiceTab.ROLL
        open = true
    }
}
