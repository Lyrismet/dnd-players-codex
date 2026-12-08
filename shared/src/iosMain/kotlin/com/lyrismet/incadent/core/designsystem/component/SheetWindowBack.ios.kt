package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.navigationevent.NavigationEventDispatcherOwner

@Composable
@ReadOnlyComposable
internal actual fun sheetWindowBackOwner(): NavigationEventDispatcherOwner? = null
