package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/** the system asked for less motion, "remove animations" on Android and "reduce motion" on iOS */
@Composable
@ReadOnlyComposable
expect fun systemReduceMotion(): Boolean
