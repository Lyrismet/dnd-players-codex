package com.lyrismet.incadent.core.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

// the screen settles first, a target may still be loading or sliding in
private val SETTLE = 600.milliseconds

/** runs the hints over [content], they only show while [enabled], in the example campaign that is under way */
@Composable
fun TutorialHost(
    controller: TutorialController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val current = controller.step.collectAsState()
    val stage = remember { TutorialStage(current) }
    val pending by controller.pending.collectAsState()
    val step = stage.step?.takeIf { enabled }
    // the targets move on every frame of a scroll, only a change of the chain counts here
    val chain by remember(enabled) {
        derivedStateOf {
            if (enabled && stage.step == null) pending.firstOrNull { stage.shows(it) } else null
        }
    }
    LaunchedEffect(chain) {
        val next = chain ?: return@LaunchedEffect
        delay(SETTLE)
        // from its first hint even when that one is scrolled away, its screen brings it back
        if (stage.shows(next)) controller.start(next.steps.first())
    }
    val target = step?.let(stage.targets::get)
    // what the hint is about is gone from the screen, so it gives way to the next one
    LaunchedEffect(step, target == null) {
        if (step == null || target != null) return@LaunchedEffect
        delay(SETTLE)
        if (step !in stage.targets) controller.next()
    }
    DisposableEffect(enabled) { onDispose { controller.pause() } }

    val shown = step != null && target != null
    Box(modifier.fillMaxSize()) {
        // a screen reader stays with the hint while it covers the screen
        Box(if (shown) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalTutorialStage provides stage.takeIf { enabled }, content = content)
        }
        if (shown) {
            NavigationBackHandler(
                state = rememberNavigationEventState(NavigationEventInfo.None),
                isBackEnabled = true,
                onBackCompleted = controller::skip,
            )
            TutorialOverlay(step, target, stage.accents[step], controller::next, controller::skip)
        }
    }
}

private fun TutorialStage.shows(chain: TutorialChain): Boolean = chain.steps.any { it in targets }
