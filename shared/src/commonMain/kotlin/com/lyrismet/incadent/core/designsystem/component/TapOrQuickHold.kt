package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.withTimeoutOrNull

// well below the platform long press (about 400 ms) but above a normal tap, so the action shows up mid-hold
const val QUICK_HOLD_DELAY_MS = 200L

/** a tap fires [onTap] on release, a hold fires [onHold] after [holdDelayMs] with the finger down, never both */
@Composable
fun Modifier.tapOrQuickHold(
    onTap: () -> Unit,
    onHold: () -> Unit,
    holdDelayMs: Long = QUICK_HOLD_DELAY_MS,
): Modifier {
    // the hold recomposes the caller with new lambdas, a gesture restarted by them would lose the release
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnHold by rememberUpdatedState(onHold)
    return semantics {
        onClick(action = {
            currentOnTap()
            true
        })
    }.pointerInput(holdDelayMs) {
        awaitEachGesture {
            awaitFirstDown()
            var released = false
            var up: PointerInputChange? = null
            val finishedInTime =
                withTimeoutOrNull(holdDelayMs) {
                    up = waitForUpOrCancellation()
                    released = up != null
                    true
                }
            when {
                finishedInTime == null -> {
                    currentOnHold()
                    // consumed so a parent tap handler does not read the release of a hold as a tap
                    waitForUpOrCancellation()?.consume()
                }
                released -> {
                    // consumed so a parent tap handler (clearing the selection) does not also fire
                    up?.consume()
                    currentOnTap()
                }
            }
        }
    }
}
