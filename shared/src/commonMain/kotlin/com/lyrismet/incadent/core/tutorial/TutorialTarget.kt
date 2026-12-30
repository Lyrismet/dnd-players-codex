package com.lyrismet.incadent.core.tutorial

import androidx.compose.foundation.border
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.navigation.LocalTabSelected

/** true while the hint [step] is on screen, never for null */
@Composable
fun isTutorialShown(step: TutorialStep?): Boolean = step != null && LocalTutorialStage.current?.step == step

/** marks what the hint [step] is about, null marks nothing and [outset] is the light left around it */
@Composable
fun Modifier.tutorialTarget(
    step: TutorialStep?,
    outset: Dp = 0.dp,
): Modifier {
    val stage = LocalTutorialStage.current
    if (stage == null || step == null || !LocalTabSelected.current) return this
    val outsetPx = with(LocalDensity.current) { outset.toPx() }
    val requester = remember { BringIntoViewRequester() }
    DisposableEffect(stage, step) { onDispose { stage.targets.remove(step) } }
    LaunchedEffect(stage.step == step) { if (stage.step == step) requester.bringIntoView() }
    return bringIntoViewRequester(requester)
        .onGloballyPositioned { stage.targets[step] = it.rectInRoot().inflate(outsetPx) }
}

/** the chip or button inside a target that the hint names, it is outlined while the hint is up */
@Composable
fun Modifier.tutorialAccent(step: TutorialStep?): Modifier {
    val stage = LocalTutorialStage.current
    if (stage == null || step == null || !LocalTabSelected.current) return this
    DisposableEffect(stage, step) { onDispose { stage.accents.remove(step) } }
    val outline = if (stage.step == step) Modifier.border(2.dp, AppPalette.GoldBright, AppShapes.Small) else Modifier
    return onGloballyPositioned { stage.accents[step] = it.rectInRoot() }.then(outline)
}

// only the part in view is lit, a target scrolled out of it is still there and gets scrolled back
private fun LayoutCoordinates.rectInRoot() =
    boundsInRoot().takeUnless { it.isEmpty } ?: Rect(positionInRoot(), size.toSize())
