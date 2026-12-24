package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
@ReadOnlyComposable
actual fun systemReduceMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()
