package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.navigation.LocalTabSelected
import kotlinx.coroutines.launch

private val SheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
private val SheetScrimColor = AppPalette.Scrim.copy(alpha = 0.66f)
private val SheetCornerRadius = 26.dp
private val SheetTopGap = 8.dp

/** inside an [AppBottomSheet] slides the sheet away and only then runs the action, for a choice that opens a screen */
val LocalSheetHideThen = staticCompositionLocalOf<(() -> Unit) -> Unit> { { action -> action() } }

/**
 * modal bottom sheet matching the design's entity/action sheets - 26dp top corners, dark surface, thin gold edge.
 * A non-null [onBlockedDismiss] keeps the sheet open on a scrim tap or a swipe down and calls it instead - a sheet
 * with unsaved input asks first, it must not disappear and only then ask.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onBlockedDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    // the sheet is a window above everything, so it must go with its tab instead of hanging over the next one
    if (!LocalTabSelected.current) return
    val blocked by rememberUpdatedState(onBlockedDismiss)
    val maxContentHeight = sheetContentMaxHeight()
    // a blocked hide can leave the sheet stopped between its anchors where it takes no taps, this sends it back up
    val expandBack = remember { mutableStateOf<(() -> Unit)?>(null) }
    // no PartiallyExpanded anchor - otherwise it opens to a ~50% anchor first and needs a drag
    // to reach full content height, even when the content would already fit
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            confirmValueChange = { target ->
                val block = blocked
                if (target == SheetValue.Hidden && block != null) {
                    block()
                    expandBack.value?.invoke()
                    false
                } else {
                    true
                }
            },
        )
    val scope = rememberCoroutineScope()
    expandBack.value = { scope.launch { sheetState.expand() } }
    val hideThen: (
        () -> Unit,
    ) -> Unit = { action -> scope.launch { sheetState.hide() }.invokeOnCompletion { action() } }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        // its own back handler sits on the tab's dispatcher and never fires, the content below handles back instead
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        shape = SheetShape,
        containerColor = AppPalette.Surface,
        scrimColor = SheetScrimColor,
        dragHandle = { AppBottomSheetDragHandle() },
        // no top inset inside the sheet: it appears and vanishes while the sheet is dragged and made the sheet jump
        contentWindowInsets = {
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
            )
        },
        // the sheet is its own window, so the app-root dismiss-on-tap never sees taps inside it
        content = {
            CompositionLocalProvider(LocalSheetHideThen provides hideThen) {
                InSheetWindowBack {
                    NavigationBackHandler(
                        state = rememberNavigationEventState(NavigationEventInfo.None),
                        isBackEnabled = true,
                        onBackCompleted = { blocked?.invoke() ?: hideThen(onDismissRequest) },
                    )
                    Box(Modifier.heightIn(max = maxContentHeight).dismissKeyboardOnTap()) { content() }
                }
            }
        },
    )
}

// back presses inside the sheet reach the handlers composed here, see sheetWindowBackOwner
@Composable
private fun InSheetWindowBack(content: @Composable () -> Unit) {
    val owner = sheetWindowBackOwner()
    if (owner ==
        null
    ) {
        content()
    } else {
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content)
    }
}

// the keyboard is left out of the cap so it does not change on every frame while the keyboard animates
@Composable
private fun sheetContentMaxHeight(): Dp {
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val topInset = WindowInsets.statusBars.getTop(density)
    val bottomInset = WindowInsets.navigationBars.getBottom(density)
    val reserved = with(density) { (SheetCornerRadius + 4.dp + SheetTopGap).roundToPx() }
    return with(density) { (windowHeight - topInset - bottomInset - reserved).coerceAtLeast(0).toDp() }
}

// Material3's Surface discards an external Modifier.border(), so the gold edge is hand-drawn here instead
@Composable
private fun AppBottomSheetDragHandle() {
    Box(modifier = Modifier.fillMaxWidth().height(SheetCornerRadius + 4.dp).sheetTopEdge(SheetCornerRadius)) {
        SheetGrabber(Modifier.align(Alignment.BottomCenter))
    }
}

/** the thin gold edge of a panel docked to the bottom, along the top and round the two top corners only */
@Composable
fun Modifier.sheetTopEdge(cornerRadius: Dp): Modifier {
    val edge = AppPalette.Gold.copy(alpha = 0.4f)
    return drawWithContent {
        drawContent()
        val radiusPx = cornerRadius.toPx()
        val path =
            Path().apply {
                moveTo(0f, radiusPx)
                arcTo(Rect(0f, 0f, radiusPx * 2, radiusPx * 2), 180f, 90f, false)
                lineTo(size.width - radiusPx, 0f)
                arcTo(Rect(size.width - radiusPx * 2, 0f, size.width, radiusPx * 2), 270f, 90f, false)
            }
        drawPath(path, color = edge, style = Stroke(width = 1.5.dp.toPx()))
    }
}

// raw "✕" glyph instead of a Material icon
@Composable
fun SheetCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    background: Color = AppPalette.BorderSubtle,
) {
    IconBadge(modifier = modifier, size = size, background = background, onClick = onClick) {
        Text("✕", fontSize = AppFontSize.Body, color = AppPalette.TextMuted)
    }
}

/** the small pill that says a panel can be dragged down, shared by the sheet shell and panels that are not sheets */
@Composable
fun SheetGrabber(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .width(40.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(AppPalette.BorderHover),
    )
}
