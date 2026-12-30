package com.lyrismet.incadent.core.tutorial

import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

/** where the hints of the screen on show point, the targets put themselves here as they are laid out */
@Stable
class TutorialStage internal constructor(
    step: State<TutorialStep?>,
) {
    val step: TutorialStep? by step
    internal val targets = mutableStateMapOf<TutorialStep, Rect>()

    // the part of a target its arrow points at, a target without one gets the arrow at its edge
    internal val accents = mutableStateMapOf<TutorialStep, Rect>()
}

/** null outside the example campaign, then nothing on a screen is a target */
val LocalTutorialStage = staticCompositionLocalOf<TutorialStage?> { null }
