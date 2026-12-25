package com.lyrismet.incadent.core.dice

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import kotlin.random.Random

internal val LargestDie = 60.dp
private const val NANOS = 1_000_000_000f
private const val TEMPO = 1.15f
private const val DIM_ALPHA = 0.6f
private const val DIM_SECONDS = 0.12f
private const val READ_SECONDS = 1.5f
private const val FADE_SECONDS = 0.18f

/** the time of a throw after so many [nanos] of a real one */
internal fun throwSeconds(nanos: Long): Float = nanos / NANOS * TEMPO

/** what a screen with a throw shows, [landed] is the roll it may show now and stays the one before while dice fly */
class DiceThrowing internal constructor(
    landed: DiceRoll?,
) {
    var landed by mutableStateOf(landed)
        internal set
    internal var flying by mutableStateOf<DiceRoll?>(null)
    internal var hand = Offset.Zero

    internal fun show(roll: DiceRoll?) {
        landed = roll
        flying = null
    }
}

/**
 * plays a new [roll] over the screen before the screen shows it, needs [DiceThrowOverlay] and [throwsFrom] on the
 * button. A roll that was there from the start and any roll with [LocalReduceMotion] show at once
 */
@Composable
fun rememberDiceThrowing(roll: DiceRoll?): DiceThrowing {
    val throwing = remember { DiceThrowing(roll) }
    val still = LocalReduceMotion.current
    SideEffect {
        if (roll != throwing.landed) {
            if (roll == null || still) throwing.show(roll) else throwing.flying = roll
        }
    }
    return throwing
}

/** the dice fly out of the middle of this button */
fun Modifier.throwsFrom(throwing: DiceThrowing): Modifier =
    onGloballyPositioned { throwing.hand = it.positionOnScreen() + it.size.center.toOffset() }

/** the dice in the air, keep it in a box, in a column or a row its empty place adds a gap */
@Composable
fun DiceThrowOverlay(throwing: DiceThrowing) {
    throwing.flying?.let { ThrowWindow(it, throwing) }
}

// the dice fly over the whole window and not over the place of the card that waits for them
private object WholeScreen : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset.Zero
}

@Composable
private fun ThrowWindow(
    roll: DiceRoll,
    throwing: DiceThrowing,
) {
    Popup(
        popupPositionProvider = WholeScreen,
        onDismissRequest = { throwing.show(roll) },
        properties = PopupProperties(focusable = true, clippingEnabled = false),
    ) {
        val clock = remember { ThrowClock() }
        val dim = AppPalette.Scrim
        // the keyboard is left out, it hides when the dice fly and must not change the table
        val tableInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        var origin by remember { mutableStateOf<Offset?>(null) }
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(roll) { detectTapGestures { throwing.show(roll) } }
                .graphicsLayer { alpha = clock.shown }
                .drawBehind { drawRect(dim, alpha = DIM_ALPHA * (clock.seconds / DIM_SECONDS).coerceAtMost(1f)) },
        ) {
            BoxWithConstraints(
                Modifier.fillMaxSize().windowInsetsPadding(tableInsets).onGloballyPositioned {
                    if (origin == null) origin = throwing.hand - it.positionOnScreen()
                },
            ) {
                origin?.let { start ->
                    val (width, height) = constraints.maxWidth.toFloat() to constraints.maxHeight.toFloat()
                    val side =
                        dieSize(roll.values.size, width, height, with(LocalDensity.current) { LargestDie.toPx() })
                    val thrown =
                        // a turned phone gets its own throw, the old path may end outside of the new window
                        remember(roll, constraints) {
                            val space = ThrowSpace(side, width, height, start.x, start.y)
                            throwDice(roll.values.size, space, Random(roll.seed))
                        }
                    PlayThrow(roll, thrown, clock, throwing)
                    DiceThrowCanvas(roll, thrown, side, { clock.seconds })
                }
            }
        }
    }
}

// the time of the throw, read only while drawing so a frame redraws and never recomposes
private class ThrowClock {
    var seconds by mutableFloatStateOf(0f)
    var shown by mutableFloatStateOf(1f)
}

/** runs the [clock] through the throw, a pause to read the values and the fade */
@Composable
private fun PlayThrow(
    roll: DiceRoll,
    thrown: DiceThrow,
    clock: ThrowClock,
    throwing: DiceThrowing,
) {
    LaunchedEffect(thrown) {
        val start = withFrameNanos { it }

        fun at(nanos: Long) = throwSeconds(nanos - start)
        val readUntil = thrown.seconds + READ_SECONDS
        while (clock.seconds < readUntil) withFrameNanos { clock.seconds = at(it) }
        throwing.landed = roll
        while (clock.shown > 0f) {
            withFrameNanos { clock.shown = (1f - (at(it) - readUntil) / FADE_SECONDS).coerceIn(0f, 1f) }
        }
        throwing.show(roll)
    }
}
