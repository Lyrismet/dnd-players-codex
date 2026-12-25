package com.lyrismet.incadent.core.dice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withCompositionLocals
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

private fun d20(value: Int) =
    DiceRoll(DicePool(mapOf(Die.D20 to 1)), listOf(value), Instant.fromEpochMilliseconds(value.toLong()))

private data class Shown(
    val landed: DiceRoll?,
    val flying: DiceRoll?,
    val throwing: DiceThrowing,
) : CircuitUiState

/** when the result of a throw replaces the one before it */
@RunWith(RobolectricTestRunner::class)
class DiceThrowingTest {
    private var roll by mutableStateOf<DiceRoll?>(null)

    private inner class Card(
        private val still: Boolean,
    ) : Presenter<Shown> {
        @Composable
        override fun present(): Shown =
            withCompositionLocals(LocalReduceMotion provides still) {
                val throwing = rememberDiceThrowing(roll)
                Shown(throwing.landed, throwing.flying, throwing)
            }
    }

    @Test
    fun `the card waits for the dice and keeps the roll before`() =
        runTest {
            roll = d20(7)
            Card(still = false).withAndroidLocals().testOnOneThread {
                assertEquals(d20(7), awaitItem().landed)
                roll = d20(12)
                val flying = awaitUntil { it.flying != null }
                assertEquals(d20(12), flying.flying)
                assertEquals(d20(7), flying.landed)
                flying.throwing.show(d20(12))
                awaitUntil { it.landed == d20(12) && it.flying == null }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `less motion shows the result at once`() =
        runTest {
            Card(still = true).withAndroidLocals().testOnOneThread {
                assertNull(awaitItem().landed)
                roll = d20(12)
                assertNull(awaitUntil { it.landed == d20(12) }.flying)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `reset clears the card without a throw`() =
        runTest {
            roll = d20(7)
            Card(still = false).withAndroidLocals().testOnOneThread {
                assertEquals(d20(7), awaitItem().landed)
                roll = null
                assertNull(awaitUntil { it.landed == null }.flying)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
