package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private const val INK_IN_MS = 150
private const val INK_HOLD_MS = 650L
private const val INK_COOL_MS = 2000
private const val INK_STILL_MS = 2000L

/** how long fresh ink shows from [rememberFreshInk] turning on to fully cooled */
val FreshInkDuration = (INK_IN_MS + INK_HOLD_MS + INK_COOL_MS).milliseconds

/**
 * how much fresh ink shows now, 0 at rest, 1 within 150 ms of [active] turning on, held 0.65 s, cooled in 2 s. With
 * [LocalReduceMotion] it is on at once for 2 s and gone at once
 */
@Composable
fun rememberFreshInk(active: Boolean): Float {
    val level = remember { Animatable(0f) }
    val still = LocalReduceMotion.current
    LaunchedEffect(active) {
        if (still) {
            if (active) {
                level.snapTo(1f)
                delay(INK_STILL_MS)
            }
            level.snapTo(0f)
        } else if (active) {
            level.animateTo(1f, tween(INK_IN_MS))
            delay(INK_HOLD_MS)
            level.animateTo(0f, tween(INK_COOL_MS))
        } else if (level.value > 0f) {
            level.animateTo(0f, tween(INK_COOL_MS))
        }
    }
    return level.value
}

/** the color of text that was just written, [base] at rest and bright gold at full [level] */
@Composable
@ReadOnlyComposable
fun inkTextColor(
    base: Color,
    level: Float,
): Color = lerp(base, AppPalette.GoldBright, level)

/** the thin gold line beside fresh text, [gap] to the left of the modified box */
@Composable
fun Modifier.inkBar(
    level: Float,
    gap: Dp = 6.dp,
): Modifier {
    val gold = AppPalette.GoldBright
    return drawBehind {
        if (level > 0f) {
            val width = 2.dp.toPx()
            drawRect(
                gold.copy(alpha = level),
                Offset(-gap.toPx() - width, 0f),
                Size(width, size.height),
            )
        }
    }
}

/** the gold outline with a soft glow of a card or row that was just changed, drawn over its own border and fill */
@Composable
fun Modifier.inkOutline(
    level: Float,
    cornerRadius: Dp = 12.dp,
): Modifier {
    val gold = AppPalette.GoldBright
    return drawWithContent {
        drawContent()
        if (level > 0f) {
            val radius = CornerRadius(cornerRadius.toPx())
            drawRoundRect(
                gold.copy(alpha = 0.18f * level),
                Offset(-3.dp.toPx(), -3.dp.toPx()),
                Size(size.width + 6.dp.toPx(), size.height + 6.dp.toPx()),
                CornerRadius(cornerRadius.toPx() + 3.dp.toPx()),
                style = Stroke(width = 6.dp.toPx()),
            )
            drawRoundRect(gold.copy(alpha = level), cornerRadius = radius, style = Stroke(1.5.dp.toPx()))
        }
    }
}
