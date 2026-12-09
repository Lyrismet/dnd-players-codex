package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val HOLD_DURATION_MS = 450
private const val RELEASE_DURATION_MS = 150
private const val FILL_START_DELAY_MS = 120
private val HoldSlop = 8.dp

// the mockup transition width .15s ease on release
private val ReleaseEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)

/** shown when a press on a [HoldToEditField] ends before the hold completes - the card wires it to a toast */
val LocalHoldTooShort = compositionLocalOf<() -> Unit> { {} }

/** the geometry of a held area - negative margins let the highlight overhang its text, as in the mockup */
data class HoldFrame(
    val marginHorizontal: Dp,
    val marginVertical: Dp,
    val paddingHorizontal: Dp,
    val paddingVertical: Dp,
    val radius: Dp,
    // spans the whole row so a short value is as easy to hold as a long one
    val fillWidth: Boolean = false,
    // a faint dashed outline that tells the area can be edited even when it holds text
    val outlined: Boolean = false,
) {
    companion object {
        val Title = HoldFrame(-6.dp, -4.dp, 6.dp, 4.dp, 10.dp)
        val Description = HoldFrame(-6.dp, -6.dp, 6.dp, 6.dp, 10.dp)

        // no overhang, the outline lines up with the neighbouring blocks and the inset keeps the text off it
        val Note = HoldFrame(0.dp, 0.dp, 12.dp, 10.dp, 10.dp, fillWidth = true, outlined = true)
        val FactLine = HoldFrame(0.dp, 0.dp, 14.dp, 4.dp, 10.dp)
    }
}

// TAPPED_CHILD - a child (a chip inside the held area) took the tap, so this is neither a hold nor a too-short press
private enum class HoldOutcome { HELD, RELEASED_EARLY, MOVED, TAPPED_CHILD }

/** a press-and-hold area with a gold fill that grows over 450 ms, reporting an early release as too-short */
@Composable
fun HoldToEditField(
    onHold: () -> Unit,
    frame: HoldFrame,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val currentOnHeld by rememberUpdatedState(onHold)
    val currentTooShort by rememberUpdatedState(LocalHoldTooShort.current)
    val slopPx = with(LocalDensity.current) { HoldSlop.toPx() }
    val holdFill = AppPalette.Gold.copy(alpha = 0.16f)
    Box(
        modifier =
            modifier
                .negativeMargin(frame.marginHorizontal, frame.marginVertical, frame.fillWidth)
                .then(
                    if (frame.outlined) {
                        Modifier.dashedBorder(AppPalette.BorderHover, cornerRadius = frame.radius)
                    } else {
                        Modifier
                    },
                ).clip(RoundedCornerShape(frame.radius))
                .drawBehind {
                    if (progress.value > 0f) {
                        // the leading edge is rounded like the field, so the fill never ends in a hard cut
                        drawRoundRect(
                            color = holdFill,
                            size = Size(size.width * progress.value, size.height),
                            cornerRadius = CornerRadius(frame.radius.toPx()),
                        )
                    }
                }.pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // the fill starts a beat late so a plain tap never flashes gold, it still ends at 450 ms
                        val fill =
                            scope.launch {
                                delay(FILL_START_DELAY_MS.toLong())
                                progress.animateTo(
                                    1f,
                                    tween(HOLD_DURATION_MS - FILL_START_DELAY_MS, easing = LinearEasing),
                                )
                            }
                        val outcome = awaitHoldOutcome(down.id, down.position, slopPx)
                        fill.cancel()
                        when (outcome) {
                            HoldOutcome.HELD -> {
                                scope.launch { progress.snapTo(0f) }
                                currentOnHeld()
                                // swallows the release so a chip under the finger does not also take it as a tap
                                consumeUntilReleased()
                                return@awaitEachGesture
                            }
                            HoldOutcome.RELEASED_EARLY, HoldOutcome.MOVED, HoldOutcome.TAPPED_CHILD -> {
                                scope.launch {
                                    progress.animateTo(0f, tween(RELEASE_DURATION_MS, easing = ReleaseEasing))
                                }
                                if (outcome == HoldOutcome.RELEASED_EARLY) currentTooShort()
                            }
                        }
                        waitForUpOrCancellation()
                    }
                }.padding(horizontal = frame.paddingHorizontal, vertical = frame.paddingVertical),
    ) {
        content()
    }
}

// lets the child overhang its slot - negative margins shrink the footprint below the child's size
private fun Modifier.negativeMargin(
    horizontal: Dp,
    vertical: Dp,
    fillWidth: Boolean = false,
): Modifier =
    layout { measurable, constraints ->
        val h = horizontal.roundToPx()
        val v = vertical.roundToPx()
        // a full-width area is measured as wide as the slot plus both overhangs, so it reports exactly the slot
        val inner =
            if (fillWidth && constraints.hasBoundedWidth) {
                (constraints.maxWidth - 2 * h).let { constraints.copy(minWidth = it, maxWidth = it, minHeight = 0) }
            } else {
                constraints.copy(minWidth = 0, minHeight = 0)
            }
        val placeable = measurable.measure(inner)
        layout((placeable.width + 2 * h).coerceAtLeast(0), (placeable.height + 2 * v).coerceAtLeast(0)) {
            placeable.placeRelative(h, v)
        }
    }

private suspend fun AwaitPointerEventScope.consumeUntilReleased() {
    do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}

private suspend fun AwaitPointerEventScope.awaitHoldOutcome(
    pointerId: PointerId,
    start: Offset,
    slopPx: Float,
): HoldOutcome =
    withTimeoutOrNull(HOLD_DURATION_MS.toLong()) { trackUntilReleased(pointerId, start, slopPx) }
        ?: HoldOutcome.HELD

private suspend fun AwaitPointerEventScope.trackUntilReleased(
    pointerId: PointerId,
    start: Offset,
    slopPx: Float,
): HoldOutcome {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == pointerId }
        val outcome = if (change == null) HoldOutcome.RELEASED_EARLY else holdOutcomeOf(change, start, slopPx)
        if (outcome != null) return outcome
    }
}

// null while the press is still being held in place
private fun holdOutcomeOf(
    change: PointerInputChange,
    start: Offset,
    slopPx: Float,
): HoldOutcome? =
    when {
        !change.pressed && change.isConsumed -> HoldOutcome.TAPPED_CHILD
        !change.pressed -> HoldOutcome.RELEASED_EARLY
        (change.position - start).getDistance() > slopPx -> HoldOutcome.MOVED
        else -> null
    }
