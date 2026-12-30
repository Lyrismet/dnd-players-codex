package com.lyrismet.incadent.core.tutorial

import com.russhwolf.settings.ObservableSettings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val KEY_DONE_PREFIX = "tutorial_done_"

/** knows which hint is on screen and which chains are still to be shown, the passed ones outlive a restart */
@Inject
@SingleIn(AppScope::class)
class TutorialController(
    private val settings: ObservableSettings,
) {
    private val _step = MutableStateFlow<TutorialStep?>(null)
    val step: StateFlow<TutorialStep?> = _step.asStateFlow()

    private val _pending =
        MutableStateFlow(TutorialChain.entries.filterNot { settings.getBoolean(KEY_DONE_PREFIX + it.tag, false) })
    val pending: StateFlow<List<TutorialChain>> = _pending.asStateFlow()

    private val _replayRequested = MutableStateFlow(false)

    /** settings asked for the hints again, the tab host answers by showing the sessions */
    val replayRequested: StateFlow<Boolean> = _replayRequested.asStateFlow()

    /** shows [step] unless its chain has been passed or another hint is up */
    fun start(step: TutorialStep) {
        if (_step.value == null && step.chain in _pending.value) _step.value = step
    }

    /** the next hint of the chain, after the last one the chain is passed */
    fun next() {
        val current = _step.value ?: return
        val following = current.chain.steps.getOrNull(current.chain.steps.indexOf(current) + 1)
        if (following == null) skip() else _step.value = following
    }

    /** closes this chain for good, the chains of the other screens are still to come */
    fun skip() {
        val chain = _step.value?.chain ?: return
        settings.putBoolean(KEY_DONE_PREFIX + chain.tag, true)
        _pending.value -= chain
        _step.value = null
    }

    /** takes the hint off the screen without passing its chain, for when the example is left */
    fun pause() {
        _step.value = null
    }

    fun replay() {
        TutorialChain.entries.forEach { settings.remove(KEY_DONE_PREFIX + it.tag) }
        _pending.value = TutorialChain.entries
        _step.value = null
        _replayRequested.value = true
    }

    fun onReplayHandled() {
        _replayRequested.value = false
    }
}
