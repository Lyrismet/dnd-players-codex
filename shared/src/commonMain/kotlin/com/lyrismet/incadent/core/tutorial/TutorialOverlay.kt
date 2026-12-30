package com.lyrismet.incadent.core.tutorial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.roundToIntRect
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.RevealWidth
import com.lyrismet.incadent.core.designsystem.component.icons.AppIcons
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.tutorial_counter_format
import incadent.shared.generated.resources.tutorial_next
import incadent.shared.generated.resources.tutorial_skip
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val SCRIM_ALPHA = 0.74f
private const val BORDER_ALPHA = 0.6f
private const val POINT_UP = 0f
private const val POINT_DOWN = 180f
private val TipShape = RoundedCornerShape(16.dp)
private val TargetRadius = 14.dp
private val Margin = 16.dp
private val TipGap = 12.dp
private val TipMaxWidth = 480.dp
private val ArrowBase = 18.dp
private val ArrowHeight = 9.dp
private val ArrowInset = 50.dp

/** the dark screen with [target] left lit and the card of the hint next to it, both rects are in root pixels */
@Composable
internal fun TutorialOverlay(
    step: TutorialStep,
    target: Rect,
    accent: Rect?,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val insets = WindowInsets.systemBars
    Layout(
        modifier =
            modifier
                .fillMaxSize()
                .litTarget(
                    target,
                    opened = step.swipe,
                    outline =
                        AppPalette.GoldBright.takeIf {
                            step.opens
                        },
                ),
        content = {
            TutorialTip(step, onNext, onSkip)
            TipArrow()
            // a tap outside the card does nothing, but the target of a hint that opens a screen is left free
            repeat(if (step.opens) SIDES else 1) { Spacer(Modifier.blockTouches()) }
        },
    ) { measurables, constraints ->
        val (tip, arrow) = measurables
        val screen = IntRect(0, 0, constraints.maxWidth, constraints.maxHeight)
        val blockers = measurables.drop(2).covering(screen, hole = target.takeIf { step.opens })
        val margin = Margin.roundToPx()
        val gap = TipGap.roundToPx()
        val top = insets.getTop(this) + margin
        val bottom = constraints.maxHeight - insets.getBottom(this) - margin
        val left = insets.getLeft(this, layoutDirection) + margin
        val right = constraints.maxWidth - insets.getRight(this, layoutDirection) - margin
        val width = (right - left).coerceIn(0, TipMaxWidth.roundToPx())
        val card = tip.measure(Constraints(width, width, 0, (bottom - top).coerceAtLeast(0)))
        val point = arrow.measure(Constraints())
        val fitsAbove = target.top - gap - card.height >= top
        val fitsBelow = target.bottom + gap + card.height <= bottom
        val above = if (step.above) fitsAbove || !fitsBelow else fitsAbove && !fitsBelow
        val y = if (above) target.top - gap - card.height else target.bottom + gap
        val cardY = y.roundToInt().coerceIn(top, maxOf(top, bottom - card.height))
        val anchor = accent?.center?.x ?: arrowAnchor(step, target)
        // a card on a wide screen stays by what it points at
        val cardX = (anchor - width / 2).roundToInt().coerceIn(left, maxOf(left, right - width))
        val arrowX =
            (anchor - point.width / 2).roundToInt().coerceIn(
                cardX + margin,
                cardX + width - margin - point.width,
            )
        layout(constraints.maxWidth, constraints.maxHeight) {
            blockers.forEach { (blocker, at) -> blocker.place(at) }
            card.place(cardX, cardY)
            val edge = 1.dp.roundToPx()
            val arrowY = if (above) cardY + card.height - edge else cardY - point.height + edge
            point.placeWithLayer(arrowX, arrowY) { rotationZ = if (above) POINT_DOWN else POINT_UP }
        }
    }
}

private const val SIDES = 4

// under the delete action of an opened row, else near the left edge or in the middle of a narrow target
private fun Density.arrowAnchor(
    step: TutorialStep,
    target: Rect,
): Float =
    if (step.swipe) {
        target.right - RevealWidth.toPx() / 2
    } else {
        minOf(target.center.x, target.left + ArrowInset.toPx())
    }

private fun Modifier.blockTouches(): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
    }

/** measures these to cover [screen] all but the [hole], each with the place it goes to */
private fun List<Measurable>.covering(
    screen: IntRect,
    hole: Rect?,
): List<Pair<Placeable, IntOffset>> {
    val areas = if (hole == null) listOf(screen) else screen.around(hole.roundToIntRect().intersect(screen))
    return zip(areas) { blocker, area ->
        blocker.measure(Constraints.fixed(area.width, area.height)) to area.topLeft
    }
}

/** the four parts of this rect that lie over, under, left and right of [hole] */
private fun IntRect.around(hole: IntRect): List<IntRect> =
    listOf(
        copy(bottom = hole.top),
        copy(top = hole.bottom),
        IntRect(left, hole.top, hole.left, hole.bottom),
        IntRect(hole.right, hole.top, right, hole.bottom),
    )

// an opened row runs off the left edge of the screen, so the light follows it there
private fun Modifier.litTarget(
    target: Rect,
    opened: Boolean,
    outline: Color?,
): Modifier =
    drawBehind {
        val radius = TargetRadius.toPx()
        val lit = if (opened) target.copy(left = -radius) else target
        val path =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                addRoundRect(RoundRect(lit, CornerRadius(radius)))
            }
        drawPath(path, AppPalette.Scrim, alpha = SCRIM_ALPHA)
        if (outline != null) {
            drawRoundRect(outline, lit.topLeft, lit.size, CornerRadius(radius), Stroke(2.dp.toPx()))
        }
    }

@Composable
private fun TutorialTip(
    step: TutorialStep,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val steps = TutorialStep.entries
    val isLast = step == steps.last()
    Column(
        modifier =
            modifier
                .shadow(16.dp, TipShape)
                .background(AppPalette.RowDivider, TipShape)
                .border(1.dp, AppPalette.Gold.copy(alpha = BORDER_ALPHA), TipShape)
                .verticalScroll(rememberScrollState())
                .padding(start = 15.dp, top = 13.dp, end = 15.dp, bottom = 12.dp),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(
                stringResource(Res.string.tutorial_counter_format, steps.indexOf(step) + 1, steps.size),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = AppFontSize.Caption,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.16.em,
                    ),
                color = AppPalette.Gold,
            )
            Text(
                stringResource(step.text),
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = AppFontSize.Large, lineHeight = 1.45.em),
                color = AppPalette.TextPrimary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = if (isLast) Arrangement.End else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLast) SkipButton(onSkip)
            // a hint that opens a screen is answered by the lit button itself
            if (!step.opens) {
                AppButton(
                    text = stringResource(Res.string.tutorial_next),
                    onClick = onNext,
                    variant = ButtonVariant.Solid,
                    height = 38.dp,
                    leading = { color -> Icon(AppIcons.Check, contentDescription = null, Modifier.size(14.dp), color) },
                )
            }
        }
    }
}

@Composable
private fun SkipButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.heightIn(min = 38.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            stringResource(Res.string.tutorial_skip),
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontSize = AppFontSize.Medium,
                    fontWeight = FontWeight.SemiBold,
                ),
            color = AppPalette.TextSecondary,
        )
    }
}

// a triangle pointing up over the edge of the card, its open side hides the border under it
@Composable
private fun TipArrow(modifier: Modifier = Modifier) {
    val border = AppPalette.Gold.copy(alpha = BORDER_ALPHA)
    val fill = AppPalette.RowDivider
    Box(
        modifier.size(ArrowBase, ArrowHeight).drawBehind {
            val sides =
                Path().apply {
                    moveTo(0f, size.height)
                    lineTo(size.width / 2, 0f)
                    lineTo(size.width, size.height)
                }
            drawPath(sides, fill)
            drawPath(sides, border, style = Stroke(1.dp.toPx()))
        },
    )
}
