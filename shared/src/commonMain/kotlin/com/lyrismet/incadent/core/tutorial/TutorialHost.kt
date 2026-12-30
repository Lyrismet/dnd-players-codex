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
import kotlin.time.Duration.Companion.seconds

// the screen settles first, a target may still be loading or sliding in
private val SETTLE = 600.milliseconds

// how long an opened screen may load, and how long the first part of the way may take to show up
private val PATIENCE = 3.seconds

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
    val step = stage.step?.takeIf { enabled }
    StartNextChain(controller, stage, enabled)
    val target = step?.let(stage.targets::get)
    // the screen the hint leads to is there
    val arrived = step != null && step.opens && step.following in stage.targets
    MoveOn(controller, stage, step, isOver = target == null || arrived, arrived)
    DisposableEffect(enabled) { onDispose { controller.pause() } }

    val shown = step != null && target != null && !arrived
    Box(modifier.fillMaxSize()) {
        // a screen reader stays with the hint while it covers the screen, unless the hint asks for a tap there
        Box(if (shown && !step.opens) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalTutorialStage provides stage.takeIf { enabled }, content = content)
        }
        if (shown) {
            NavigationBackHandler(
                state = rememberNavigationEventState(NavigationEventInfo.None),
                // back is one more way out of a session the hint asks to leave
                isBackEnabled = !step.opens,
                onBackCompleted = controller::skip,
            )
            TutorialOverlay(step, target, stage.accents[step], controller::next, controller::skip)
        }
    }
}

@Composable
private fun StartNextChain(
    controller: TutorialController,
    stage: TutorialStage,
    enabled: Boolean,
) {
    val pending by controller.pending.collectAsState()
    // the targets move on every frame of a scroll, only a change of the chain counts here
    val chain by remember(enabled) {
        derivedStateOf {
            if (enabled && stage.step == null) pending.firstOrNull { stage.shows(it) } else null
        }
    }
    LaunchedEffect(chain) {
        val next = chain ?: return@LaunchedEffect
        // the tabs are there before the first screen has loaded, so a later part does not run ahead at once
        delay(if (next == pending.first()) SETTLE else PATIENCE)
        // from its first hint even when that one is scrolled away, its screen brings it back
        if (stage.shows(next)) controller.start(next.steps.first())
    }
}

/** a hint that [isOver], done or with its element gone from the screen, gives way to the next one */
@Composable
private fun MoveOn(
    controller: TutorialController,
    stage: TutorialStage,
    step: TutorialStep?,
    isOver: Boolean,
    arrived: Boolean,
) {
    LaunchedEffect(step, isOver, arrived) {
        if (step == null || !isOver) return@LaunchedEffect
        delay(if (step.opens && !arrived) PATIENCE else SETTLE)
        // on a slow frame the element may be laid out by now with this effect not restarted yet
        if (arrived || step !in stage.targets) controller.next()
    }
}

private fun TutorialStage.shows(chain: TutorialChain): Boolean = chain.steps.any { it in targets }
