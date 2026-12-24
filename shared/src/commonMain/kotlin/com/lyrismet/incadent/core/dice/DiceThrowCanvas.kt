package com.lyrismet.incadent.core.dice

import androidx.compose.animation.core.EaseOutBack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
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
private const val GLYPH_SHARE = 0.77f
private const val LIGHT_FLAT = 0.55f

private const val BADGE_RADIUS = 0.2f
private const val BADGE_CENTRE = 0.42f
private const val BADGE_TEXT = 0.22f
private const val BADGE_POP_SECONDS = 0.2f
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
) {
    val faces = rememberFaces(roll, side)
    val colors =
        DieColors(
            side = AppPalette.Surface,
            lit = AppPalette.SurfaceElevated,
            dark = AppPalette.Scrim,
            line = AppPalette.GoldBright,
            edge = AppPalette.Gold.copy(alpha = 0.35f),
            badge = AppPalette.Gold,
        )
    Canvas(modifier.fillMaxSize()) {
        val now = seconds()
        val shown =
            thrown.dice.indices
                .filter { now >= thrown.dice[it].leavesAt }
                .map { it to thrown.dice[it].poseAt(now) }
                .sortedBy { (_, pose) -> pose.height }
        shown.forEach { (_, pose) -> drawShadow(pose, side, colors.dark) }
        shown.forEach { (index, pose) ->
            val face = faces[index]
            drawDie(pose, side, face, colors)
            val sinceRest = (now - thrown.dice[index].restsAt) / BADGE_POP_SECONDS
            if (sinceRest > 0f) {
                drawBadge(pose, side, face, colors, EaseOutBack.transform(sinceRest.coerceAtMost(1f)))
            }
        }
    }
}

private class DieColors(
    val side: Color,
    val lit: Color,
    val dark: Color,
    val line: Color,
    val edge: Color,
    val badge: Color,
)

private class DieFace(
    val glyph: DieGlyph,
    val label: TextLayoutResult,
    val value: TextLayoutResult,
)

// the numbers follow the size of the die and not the font scale of the phone
@Composable
private fun rememberFaces(
    roll: DiceRoll,
    side: Float,
): List<DieFace> {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    val valueStyle =
        AppText
            .numeral(with(density) { (side * BADGE_TEXT).toSp() }, FontWeight.ExtraBold)
            .copy(color = AppPalette.Background)
    val labelColor = AppPalette.GoldBright
    return remember(roll, side) {
        val labels =
            roll.pool.counts.keys.associateWith { die ->
                val glyph = dieGlyph(die.sides)
                val size = with(density) { (side * GLYPH_SHARE * glyph.textSize / DIE_VIEWBOX).toSp() }
                glyph to measurer.measure(glyph.label, valueStyle.copy(fontSize = size, color = labelColor))
            }
        val values = roll.values.distinct().associateWith { measurer.measure(it.toString(), valueStyle) }
        roll.dice.zip(roll.values) { die, value ->
            val (glyph, label) = labels.getValue(die)
            DieFace(glyph, label, values.getValue(value))
        }
    }
}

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
    face: DieFace,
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
            .map { pose.turn * it }
            .filter { it[2, 2] > SHOWN_FROM }
            .sortedBy { it[2, 2] }
            .forEach { drawSide(it, size, corner, face, colors) }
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
    face: DieFace,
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
        val glyph = face.glyph
        val unit = size * GLYPH_SHARE / DIE_VIEWBOX
        withTransform({
            scale(unit, unit, Offset.Zero)
            translate(-DIE_VIEWBOX / 2, -DIE_VIEWBOX / 2)
        }) {
            drawDieOutline(glyph, colors.line)
        }
        val text = face.label.size
        drawText(
            face.label,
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

// the value a die shows, it pops up when the die stops and never turns with it
private fun DrawScope.drawBadge(
    pose: DiePose,
    side: Float,
    face: DieFace,
    colors: DieColors,
    pop: Float,
) {
    val centre = middle(pose, side) + Offset(side, side) * BADGE_CENTRE
    scale(pop, centre) {
        val text = face.value.size
        val radius = side * BADGE_RADIUS
        // a hundred is wider than the circle
        val half = maxOf(radius, text.width / 2f + radius / 3)
        drawRoundRect(colors.badge, centre - Offset(half, radius), Size(half * 2, radius * 2), CornerRadius(radius))
        drawText(face.value, topLeft = centre - Offset(text.width / 2f, text.height / 2f))
    }
}
