package com.lyrismet.incadent.core.toast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

// shared by every screen-level toast - SessionList's rename confirmation, Codex's quick-add confirmation
const val TOAST_DURATION_MS = 3200L

/** nulls the value back out [after] a while - a non-null value (even the same text) restarts the timer */
@Composable
fun <T> MutableState<T?>.autoDismiss(after: Duration = TOAST_DURATION_MS.milliseconds) {
    LaunchedEffect(value) {
        if (value != null) {
            delay(after)
            value = null
        }
    }
}
