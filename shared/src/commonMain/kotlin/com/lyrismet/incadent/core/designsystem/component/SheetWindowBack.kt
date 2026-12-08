package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.navigationevent.NavigationEventDispatcherOwner

/** the back dispatcher of a sheet drawn in its own window, null when the sheet shares the app's window */
@Composable
@ReadOnlyComposable
internal expect fun sheetWindowBackOwner(): NavigationEventDispatcherOwner?
