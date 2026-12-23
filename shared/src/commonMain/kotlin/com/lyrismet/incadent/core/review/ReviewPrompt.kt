package com.lyrismet.incadent.core.review

import com.russhwolf.settings.ObservableSettings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private const val KEY_REVIEW_ASKED_AT = "review_asked_at"
private val REVIEW_INTERVAL = 7.days

/** a fight saved into a session asks for the store review at most once a week, App hands it to the store */
@Inject
@SingleIn(AppScope::class)
class ReviewPrompt(
    private val settings: ObservableSettings,
) {
    private val _requested = MutableStateFlow(false)
    val requested: StateFlow<Boolean> = _requested.asStateFlow()

    fun ask(now: Instant = Clock.System.now()) {
        val last = settings.getLongOrNull(KEY_REVIEW_ASKED_AT)?.let(Instant::fromEpochMilliseconds)
        // a date ahead of now means the clock was set back, it must not silence the review
        if (last != null && now - last in Duration.ZERO..<REVIEW_INTERVAL) return
        settings.putLong(KEY_REVIEW_ASKED_AT, now.toEpochMilliseconds())
        _requested.value = true
    }

    fun onHandled() {
        _requested.value = false
    }
}
