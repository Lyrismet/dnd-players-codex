package com.lyrismet.incadent.feature.campaign.data.remote

import co.touchlab.kermit.Logger
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.retryWhen

/** reopens a Firestore listener that failed, waiting longer after each failure in a row */
internal fun <T> Flow<T>.retryWithBackoff(
    what: String,
    onError: suspend FlowCollector<T>.(Throwable) -> Unit = {},
): Flow<T> =
    retryWhen { error, attempt ->
        Logger.w(error) { "$what failed" }
        onError(error)
        delay(RETRY_BASE_MS shl attempt.coerceAtMost(MAX_BACKOFF_SHIFT).toInt())
        true
    }

private const val RETRY_BASE_MS = 2_000L

// at most about a minute between retries
private const val MAX_BACKOFF_SHIFT = 5L
