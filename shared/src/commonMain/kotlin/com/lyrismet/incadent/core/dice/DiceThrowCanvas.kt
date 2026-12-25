package com.lyrismet.incadent.core.dice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.icons.DIE_VIEWBOX
import com.lyrismet.incadent.core.designsystem.component.icons.DieGlyph
import com.lyrismet.incadent.core.designsystem.component.icons.dieGlyph
import com.lyrismet.incadent.core.designsystem.component.icons.drawDieOutline
import com.lyrismet.incadent.core.designsystem.numeral

// a die is drawn from right above, a flying one is a little larger and lifted off its shadow
private const val GROWS_BY_HEIGHT = 0.1f
private const val LIFT_BY_HEIGHT = 0.4f
private const val SHOWN_FROM = 0.02f
private const val SIDE_CORNER = 0.22f
private const val SHARP_CORNER = 0.1f
private const val GLYPH_SHARE = 0.9f

// the number is what the throw is watched for, so it is larger than on the small icon
private const val NUMBER_SHARE = 1.25f
private const val THREE_DIGITS_SHARE = 0.66f
private const val LIGHT_FLAT = 0.55f
private const val FADED_LINE = 0.6f

// shares no divisor with a d6 and larger dice, so their six sides get six different numbers
private const val NEXT_SIDE = 7
private const val LIGHT_FROM_LEFT = 0.35f
private const val LIGHT_FROM_TOP = 0.5f
private const val FAR_SIDE = 0.4f
private const val SHADOW_ALPHA = 0.75f
private const val SHADOW_CORE = 0.55f

/** one moment of the throw, dice in the air are drawn over the ones on the table */
@Composable
internal fun DiceThrowCanvas(
    roll: DiceRoll,
    thrown: DiceThrow,
    side: Float,
    seconds: () -> Float,
    modifier: Modifier = Modifier,
    faded: Boolean = false,
) {
    val style = numberStyle(faded)
    val sides = rememberSides(roll, side, style)
    val colors = dieColors(style.color)
    Canvas(modifier.fillMaxSize()) {
        val now = seconds()
        val shown =
            thrown.dice.indices
                .filter { thrown.dice[it].seenAt(now) }
                .map { it to thrown.dice[it].poseAt(now) }
                .sortedBy { (_, pose) -> pose.height }
        shown.forEach { (_, pose) -> drawShadow(pose, side, colors.dark) }
        shown.forEach { (index, pose) -> drawDie(pose, side, sides[index], colors) }
    }
}

/** dice picked for a throw, each shows what kind it is by its highest number */
@Composable
internal fun WaitingDiceCanvas(
    pool: DicePool,
    side: Float,
    modifier: Modifier = Modifier,
    spots: () -> Map<TrayDie, Spot>,
) {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    val style = numberStyle(faded = true)
    val colors = dieColors(style.color)
    val sides =
        remember(pool.counts.keys, side) {
            Die.entries.associateWith { die ->
                val glyph = dieGlyph(die.sides)
                val size = with(density) { (side * GLYPH_SHARE * glyph.textSize / DIE_VIEWBOX).toSp() }
                List(DieTurn.sides.size) { DieSide(glyph, measurer.measure(glyph.label, style.copy(fontSize = size))) }
            }
        }
    Canvas(modifier.fillMaxSize()) {
        spots().forEach { (die, spot) ->
            // the numbers are measured for the size the die ends with
            scale(spot.side / side, spot.centre) {
                val pose = DiePose(spot.centre.x / side, spot.centre.y / side, 0f, DieTurn.flat(0f))
                drawShadow(pose, side, colors.dark)
                drawDie(pose, side, sides.getValue(die.die), colors)
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun dieColors(line: Color) =
    DieColors(
        side = AppPalette.Surface,
        lit = AppPalette.SurfaceElevated,
        dark = AppPalette.Scrim,
        line = line,
        edge = AppPalette.Gold.copy(alpha = 0.35f),
    )

@Composable
@ReadOnlyComposable
private fun numberStyle(faded: Boolean): TextStyle {
    val color = if (faded) lerp(AppPalette.Surface, AppPalette.GoldBright, FADED_LINE) else AppPalette.GoldBright
    return AppText.numeral(TextUnit.Unspecified, FontWeight.ExtraBold).copy(color = color)
}

private class DieColors(
    val side: Color,
    val lit: Color,
    val dark: Color,
    val line: Color,
    val edge: Color,
)

private class DieSide(
    val glyph: DieGlyph,
    val number: TextLayoutResult,
)

// the numbers follow the size of the die and not the font scale of the phone
@Composable
private fun rememberSides(
    roll: DiceRoll,
    side: Float,
    style: TextStyle,
): List<List<DieSide>> {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    return remember(roll, side, style) {
        val measured = mutableMapOf<Pair<Die, Int>, TextLayoutResult>()
        roll.dice.zip(roll.values) { die, value ->
            val glyph = dieGlyph(die.sides)
            sideNumbers(die, value).map { number ->
                val label =
                    measured.getOrPut(die to number) {
                        val text = number.toString()
                        val share = NUMBER_SHARE * if (text.length > 2) THREE_DIGITS_SHARE else 1f
                        val size = side * GLYPH_SHARE * share * glyph.textSize / DIE_VIEWBOX
                        measurer.measure(text, style.copy(fontSize = with(density) { size.toSp() }))
                    }
                DieSide(glyph, label)
            }
        }
    }
}

/** the numbers in the order of [DieTurn.sides], the first side is the one that ends up on top and has the [value] */
internal fun sideNumbers(
    die: Die,
    value: Int,
): List<Int> = DieTurn.sides.indices.map { (value - 1 + it * NEXT_SIDE) % die.sides + 1 }

// the higher a die flies the wider and fainter its shadow is
private fun DrawScope.drawShadow(
    pose: DiePose,
    side: Float,
    color: Color,
) {
    val height = pose.height.coerceAtLeast(0f)
    val radius = side * (0.82f + 0.16f * height)
    val centre = Offset(pose.x + 0.05f * height, pose.y + 0.13f + 0.1f * height) * side
    val alpha = SHADOW_ALPHA / (1f + 0.9f * height)
    drawCircle(
        Brush.radialGradient(
            0f to color.copy(alpha = alpha),
            SHADOW_CORE to color.copy(alpha = alpha * 0.8f),
            1f to color.copy(alpha = 0f),
            center = centre,
            radius = radius,
        ),
        radius,
        centre,
    )
}

private fun DrawScope.drawDie(
    pose: DiePose,
    side: Float,
    sides: List<DieSide>,
    colors: DieColors,
) {
    val size = side * (1f + GROWS_BY_HEIGHT * pose.height.coerceAtLeast(0f))
    val centre = middle(pose, side)
    // rounded corners of neighbour sides leave a gap, a die on its edge gets sharper ones
    val corner =
        CornerRadius(
            size * (SHARP_CORNER + (SIDE_CORNER - SHARP_CORNER) * (2f - 2f * pose.turn.support).coerceIn(0f, 1f)),
        )
    translate(centre.x, centre.y) {
        DieTurn.sides
            .mapIndexed { index, turned -> pose.turn * turned to sides[index] }
            .filter { (turn, _) -> turn[2, 2] > SHOWN_FROM }
            .sortedBy { (turn, _) -> turn[2, 2] }
            .forEach { (turn, dieSide) -> drawSide(turn, size, corner, dieSide, colors) }
    }
}

private fun middle(
    pose: DiePose,
    side: Float,
) = Offset(pose.x, pose.y - LIFT_BY_HEIGHT * pose.height.coerceAtLeast(0f)) * side

// a side seen at an angle is the same square drawn through the turn of the die
private fun DrawScope.drawSide(
    turn: DieTurn,
    size: Float,
    corner: CornerRadius,
    dieSide: DieSide,
    colors: DieColors,
) {
    val matrix =
        Matrix().apply {
            this[0, 0] = turn[0, 0]
            this[0, 1] = turn[1, 0]
            this[1, 0] = turn[0, 1]
            this[1, 1] = turn[1, 1]
            this[3, 0] = turn[0, 2] * size / 2
            this[3, 1] = turn[1, 2] * size / 2
        }
    withTransform({ transform(matrix) }) {
        val topLeft = Offset(-size / 2, -size / 2)
        val square = Size(size, size)
        drawRoundRect(sideColor(turn, colors), topLeft, square, corner)
        drawRoundRect(colors.edge, topLeft, square, corner, Stroke(1.dp.toPx()))
        val glyph = dieSide.glyph
        val unit = size * GLYPH_SHARE / DIE_VIEWBOX
        withTransform({
            scale(unit, unit, Offset.Zero)
            translate(-DIE_VIEWBOX / 2, -DIE_VIEWBOX / 2)
        }) {
            drawDieOutline(glyph, colors.line)
        }
        val text = dieSide.number.size
        drawText(
            dieSide.number,
            topLeft =
                Offset(
                    -text.width / 2f,
                    (glyph.textCentre - DIE_VIEWBOX / 2) * unit - text.height / 2f,
                ),
        )
    }
}

// the light falls from the top left, a side flat on the table has its own color
private fun sideColor(
    turn: DieTurn,
    colors: DieColors,
): Color {
    val light = (LIGHT_FLAT * turn[2, 2] - LIGHT_FROM_LEFT * turn[0, 2] - LIGHT_FROM_TOP * turn[1, 2]).coerceIn(0f, 1f)
    return if (light < LIGHT_FLAT) {
        lerp(colors.dark, colors.side, FAR_SIDE + (1f - FAR_SIDE) * light / LIGHT_FLAT)
    } else {
        lerp(colors.side, colors.lit, (light - LIGHT_FLAT) / (1f - LIGHT_FLAT))
    }
}
