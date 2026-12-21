package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import kotlinx.browser.window

@Composable
@ReadOnlyComposable
actual fun systemReduceMotion(): Boolean = window.matchMedia("(prefers-reduced-motion: reduce)").matches
