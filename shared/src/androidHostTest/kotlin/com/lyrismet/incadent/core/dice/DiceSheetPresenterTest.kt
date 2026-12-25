package com.lyrismet.incadent.core.dice

import androidx.compose.runtime.Composable
import app.cash.turbine.ReceiveTurbine
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

// every die lands on its highest side, so a throw is known ahead
private object Highest : Random() {
    override fun nextBits(bitCount: Int): Int = error("unused")

    override fun nextInt(
        from: Int,
        until: Int,
    ): Int = until - 1
}

private object Epoch : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(0)
}

private data class Host(
    val dice: DiceSheetState?,
    val open: () -> Unit,
) : CircuitUiState

// stands in for the fights, each of them embeds the sheet the same way
private class HostPresenter(
    private val history: DiceHistory,
) : Presenter<Host> {
    @Composable
    override fun present(): Host = presentDiceSheet(history, Highest, Epoch).let { Host(it.state, it.open) }
}

private suspend fun ReceiveTurbine<Host>.sheet(check: (DiceSheetState) -> Boolean = { true }): DiceSheetState =
    checkNotNull(awaitUntil { state -> state.dice?.let(check) == true }.dice)

@RunWith(RobolectricTestRunner::class)
class DiceSheetPresenterTest {
    private val history = DiceHistory()

    @Test
    fun `a throw shows its total on the card and goes to the history`() =
        runTest {
            HostPresenter(history).withAndroidLocals().testOnOneThread {
                awaitItem().open()
                sheet().eventSink(DiceEvent.DieStepped(Die.D8, 1))
                sheet { !it.table.pool.isEmpty }.eventSink(DiceEvent.BonusStepped(1))
                sheet { it.table.pool.bonus == 1 }.eventSink(DiceEvent.Rolled)

                val thrown = sheet { it.table.last != null }
                assertEquals(9, thrown.table.last?.total)
                assertEquals(listOf(9), thrown.history.map { it.roll.total })
                assertEquals(0L, thrown.history.single().minutesAgo)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `reset clears the table and keeps the history`() =
        runTest {
            HostPresenter(history).withAndroidLocals().testOnOneThread {
                awaitItem().open()
                sheet().eventSink(DiceEvent.DieStepped(Die.D20, 1))
                sheet { !it.table.pool.isEmpty }.eventSink(DiceEvent.Rolled)
                sheet { it.table.last != null }.eventSink(DiceEvent.Reset)

                val reset = sheet { it.table == DiceTable() }
                assertEquals(1, reset.history.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `an empty table does not throw`() =
        runTest {
            HostPresenter(history).withAndroidLocals().testOnOneThread {
                awaitItem().open()
                val empty = sheet()
                empty.eventSink(DiceEvent.Rolled)
                empty.eventSink(DiceEvent.TabSelected(DiceTab.HISTORY))
                assertTrue(sheet { it.tab == DiceTab.HISTORY }.history.isEmpty())
                assertTrue(history.rolls.value.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `closing hides the sheet and another screen sees the same history`() =
        runTest {
            HostPresenter(history).withAndroidLocals().testOnOneThread {
                awaitItem().open()
                sheet().eventSink(DiceEvent.DieStepped(Die.D6, 2))
                sheet { !it.table.pool.isEmpty }.eventSink(DiceEvent.Rolled)
                sheet { it.table.last != null }.eventSink(DiceEvent.Closed)
                assertNull(awaitUntil { it.dice == null }.dice)
                cancelAndIgnoreRemainingEvents()
            }
            HostPresenter(history).withAndroidLocals().testOnOneThread {
                awaitItem().open()
                val other = sheet()
                assertEquals(listOf(12), other.history.map { it.roll.total })
                assertNull(other.table.last)
                other.eventSink(DiceEvent.HistoryCleared)
                sheet { it.history.isEmpty() }
                cancelAndIgnoreRemainingEvents()
            }
        }
}
