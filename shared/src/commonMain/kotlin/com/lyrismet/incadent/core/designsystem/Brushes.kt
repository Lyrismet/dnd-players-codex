package com.lyrismet.incadent.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.SolidColor

/** cursor color for every hand-rolled BasicTextField (search field, session title) - [AppPalette.Gold] everywhere */
val GoldCursorBrush: SolidColor
    @Composable @ReadOnlyComposable
    get() = SolidColor(AppPalette.Gold)
