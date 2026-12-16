package com.lyrismet.incadent.core.change

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Duration

private class LastSeen<T>(
    var value: T? = null,
)

/**
 * what [diff] finds between the previous and the current [value], worked out once per new value in the same frame and
 * dropped after [window] so it plays once. A null [value] is still loading and skipped, the first one is diffed with
 * null
 */
@Composable
fun <T : Any, R : Any> rememberFreshChange(
    value: T?,
    empty: R,
    window: Duration,
    diff: (before: T?, after: T) -> R,
): R {
    val last = remember { LastSeen<T>() }
    val playing = remember { LastSeen<R>() }
    // a load that changes nothing keeps the change still playing, so an unrelated write does not cut it short
    val change =
        remember(value) {
            val found = if (value == null) empty else diff(last.value, value).also { last.value = value }
            if (found == empty) playing.value ?: empty else found.also { playing.value = it }
        }
    var spent by remember { mutableStateOf<R?>(null) }
    LaunchedEffect(change) {
        delay(window)
        spent = change
    }
    return if (spent === change) empty else change
}
