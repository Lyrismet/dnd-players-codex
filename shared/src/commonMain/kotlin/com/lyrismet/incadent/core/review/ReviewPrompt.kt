package com.lyrismet.incadent.core.review

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ReviewStage { IDLE, REQUESTED, DONE }

/** a fight saved into a session asks for the store review once per launch, App hands it to the store */
@Inject
@SingleIn(AppScope::class)
class ReviewPrompt {
    private val _stage = MutableStateFlow(ReviewStage.IDLE)
    val stage: StateFlow<ReviewStage> = _stage.asStateFlow()

    fun ask() {
        _stage.compareAndSet(ReviewStage.IDLE, ReviewStage.REQUESTED)
    }

    fun onHandled() {
        _stage.value = ReviewStage.DONE
    }
}
