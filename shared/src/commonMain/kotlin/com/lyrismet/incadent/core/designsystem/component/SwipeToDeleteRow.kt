package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.icons.AppIcons
import com.lyrismet.incadent.core.designsystem.component.icons.QuillIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

// the hint about the swipe opens the row this far and points its arrow at what it reveals
internal val RevealWidth = 96.dp
private val EditIconSize = 20.dp
private val EditLabelGap = 5.dp
private val FullSwipeWidth = 190.dp
private val MaxDragWidth = 300.dp
private val RowCornerRadius = 14.dp

private const val SWIPE_ANIMATION_DURATION_MS = 300

private const val COLLAPSE_ANIMATION_DURATION_MS = 220
private const val REMOVAL_GRACE_MS = 1000L

// top and bottom edges converge on the center as the row collapses, Gmail-delete-style, not a one-sided slide
private val CollapseExit =
    shrinkVertically(tween(COLLAPSE_ANIMATION_DURATION_MS), shrinkTowards = Alignment.CenterVertically) +
        fadeOut(tween(COLLAPSE_ANIMATION_DURATION_MS))

private val RowShape = RoundedCornerShape(RowCornerRadius)

// matches the mockup swipe/snap transition cubic-bezier(.2,.8,.2,1)
private val SwipeEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

// live drag writes a plain float synchronously and the animatable only takes over after release
private class SwipeState(
    val fullWidthPx: Float,
    val maxDragPx: Float,
    // a right swipe only exists when the row has an edit action - otherwise the row can't travel right at all
    val canSwipeRight: Boolean,
) {
    var isDragging by mutableStateOf(false)
    var dragPx by mutableFloatStateOf(0f)
    val settledOffset = Animatable(0f)

    val offsetPx: Float get() = if (isDragging) dragPx else settledOffset.value

    fun onDragStart() {
        isDragging = true
        dragPx = settledOffset.value
    }

    fun onDrag(delta: Float) {
        dragPx = (dragPx + delta).coerceIn(-maxDragPx, if (canSwipeRight) maxDragPx else 0f)
    }

    suspend fun onDragEnd(
        onDeleteRequest: () -> Unit,
        onEditRequested: (() -> Unit)?,
    ) {
        val releasedAt = dragPx
        isDragging = false
        settledOffset.snapTo(releasedAt)
        // a full swipe commits from where the finger left the row - a right swipe opens the editor and settles
        when {
            -releasedAt > fullWidthPx -> onDeleteRequest()
            releasedAt > fullWidthPx && onEditRequested != null -> {
                onEditRequested()
                settle()
            }
            else -> settle()
        }
    }

    // a cancelled gesture is not a release, so it returns to rest and never commits a delete
    suspend fun onDragCancel() {
        val cancelledAt = dragPx
        isDragging = false
        settledOffset.snapTo(cancelledAt)
        settle()
    }

    // rows never rest partially revealed, so every settle goes back to the original position
    suspend fun settle() {
        settledOffset.animateTo(0f, animationSpec = tween(SWIPE_ANIMATION_DURATION_MS, easing = SwipeEasing))
    }

    // brings a row back to rest without animation, for when the delete did not happen after all
    suspend fun reset() {
        settledOffset.snapTo(0f)
    }
}

/** the swipe-right action of a row - its labels are the resting and the fully-pulled captions */
data class SwipeEditAction(
    val label: String,
    val releaseLabel: String,
    val onEdit: () -> Unit,
)

// swipe-left-to-delete row chrome, the caller owns the real delete - a row without editAction stays delete-only
@Composable
fun SwipeToDeleteRow(
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
    deleteContentDescription: String? = null,
    editAction: SwipeEditAction? = null,
    // the row stands open to its delete action, for a hint about the swipe
    open: Boolean = false,
    content: @Composable () -> Unit,
) {
    val onEditRequested = editAction?.onEdit
    // the gesture outlives recompositions, so it reads the latest edit callback instead of the first one
    val currentOnEdit by rememberUpdatedState(onEditRequested)
    val peekPx by rememberPeek(open)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val state =
        remember(onEditRequested != null) {
            with(density) {
                SwipeState(FullSwipeWidth.toPx(), MaxDragWidth.toPx(), canSwipeRight = onEditRequested != null)
            }
        }
    // collapses in place first, Gmail-style, instead of just vanishing once the row is actually deleted
    var isRemoving by remember { mutableStateOf(false) }
    val currentOnDeleteRequest by rememberUpdatedState(onDeleteRequest)
    LaunchedEffect(isRemoving) {
        if (isRemoving) {
            delay(COLLAPSE_ANIMATION_DURATION_MS.toLong())
            currentOnDeleteRequest()
            // still composed after the grace period means nothing was deleted, so bring the row back
            delay(REMOVAL_GRACE_MS)
            state.reset()
            isRemoving = false
        }
    }

    AnimatedVisibility(
        visible = !isRemoving,
        enter = EnterTransition.None,
        exit = CollapseExit,
        modifier = modifier,
    ) {
        // a real drag always wins, the peek only nudges the row while it is otherwise at rest
        val totalOffsetPx = { if (state.isDragging) state.offsetPx else state.offsetPx + peekPx }
        Box {
            // each side paints only while the row travels towards it - at rest neither background is visible
            editAction?.let { action -> SwipeEditBackground(totalOffsetPx, state.fullWidthPx, action) }
            SwipeDeleteBackground(totalOffsetPx, state.fullWidthPx, deleteContentDescription)
            Box(
                modifier =
                    Modifier
                        .offset { IntOffset(totalOffsetPx().roundToInt(), 0) }
                        .pointerInput(state) {
                            detectHorizontalDragGestures(
                                onDragStart = { state.onDragStart() },
                                onDragEnd = {
                                    scope.launch { state.onDragEnd({ isRemoving = true }, currentOnEdit) }
                                },
                                onDragCancel = { scope.launch { state.onDragCancel() } },
                            ) { change, dragAmount ->
                                change.consume()
                                state.onDrag(dragAmount)
                            }
                        },
            ) {
                content()
            }
        }
    }
}

@Composable
private fun rememberPeek(open: Boolean): State<Float> {
    val revealPx = with(LocalDensity.current) { RevealWidth.toPx() }
    val duration = if (LocalReduceMotion.current) 0 else SWIPE_ANIMATION_DURATION_MS
    return animateFloatAsState(if (open) -revealPx else 0f, tween(duration, easing = SwipeEasing))
}

// the revealed left side of a right swipe - dim gold, brighter past the full-swipe point, quill over the label
@Composable
private fun BoxScope.SwipeEditBackground(
    offsetPx: () -> Float,
    fullWidthPx: Float,
    action: SwipeEditAction,
) {
    // only the two thresholds are read here, so the background recomposes when one is crossed and not on every frame
    val isRevealed by remember(offsetPx) { derivedStateOf { offsetPx() > 0f } }
    val isPastFull by remember(offsetPx, fullWidthPx) { derivedStateOf { offsetPx() > fullWidthPx } }
    if (!isRevealed) return
    SwipeBackground(
        anchor = Alignment.CenterStart,
        color = if (isPastFull) AppPalette.GoldBright else AppPalette.GoldDim,
        revealPx = offsetPx,
    ) {
        QuillIcon(size = EditIconSize, tint = AppPalette.Background)
        Spacer(Modifier.height(EditLabelGap))
        Text(
            if (isPastFull) action.releaseLabel else action.label,
            style =
                MaterialTheme.typography.labelMedium.copy(
                    fontSize = AppFontSize.Small,
                    fontWeight = FontWeight.Bold,
                ),
            color = AppPalette.Background,
        )
    }
}

// the revealed right side of a left swipe - maroon, a deeper maroon past the full-swipe point
@Composable
private fun BoxScope.SwipeDeleteBackground(
    offsetPx: () -> Float,
    fullWidthPx: Float,
    deleteContentDescription: String?,
) {
    val isRevealed by remember(offsetPx) { derivedStateOf { offsetPx() < 0f } }
    val isPastFull by remember(offsetPx, fullWidthPx) { derivedStateOf { -offsetPx() > fullWidthPx } }
    if (!isRevealed) return
    SwipeBackground(
        anchor = Alignment.CenterEnd,
        color = if (isPastFull) AppPalette.MaroonHover else AppPalette.Maroon,
        revealPx = { -offsetPx() },
    ) {
        Icon(AppIcons.Delete, contentDescription = deleteContentDescription, tint = AppPalette.MaroonBright)
    }
}

// the row-sized background of one swipe direction - the row slides over it, so only the side it opens shows.
// the action content keeps its own width (at least RevealWidth), hugs the row edge and is never clipped
@Composable
private fun BoxScope.SwipeBackground(
    anchor: Alignment,
    color: Color,
    revealPx: () -> Float,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier =
            Modifier
                .matchParentSize()
                .clip(RowShape)
                .background(color),
    ) {
        Column(
            modifier =
                Modifier
                    .align(anchor)
                    .layout { measurable, constraints ->
                        // the label column grows with the pull, read here so a drag frame only re-measures it
                        val width = max(RevealWidth.roundToPx().toFloat(), revealPx()).roundToInt()
                        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    }.fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}
