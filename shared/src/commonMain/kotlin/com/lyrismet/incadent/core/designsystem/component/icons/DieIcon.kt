package com.lyrismet.incadent.core.designsystem.component.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.centeredLine
import com.lyrismet.incadent.core.designsystem.numeral

internal const val DIE_VIEWBOX = 24f
private const val DIE_STROKE = 1.6f
private const val PERCENT_SIDES = 100

// outline, number size and the number's vertical centre in the 24 unit box of the mockup's set (block 9a)
internal class DieGlyph(
    val label: String,
    outline: String,
    val textSize: Float,
    val textCentre: Float,
) {
    val path: Path = PathParser().parsePathString(outline).toPath()
}

private val Glyphs =
    mapOf(
        4 to DieGlyph("4", "M12 2.5l10 18H2z", 7.5f, 13.9f),
        6 to DieGlyph("6", "M4 4h16v16H4z", 9f, 12.2f),
        8 to DieGlyph("8", "M12 1.5l10.5 10.5L12 22.5 1.5 12z", 8f, 12.3f),
        10 to DieGlyph("10", "M12 1.5l10 9.5-10 11.5-10-11.5z", 6.6f, 12.2f),
        12 to DieGlyph("12", "M12 1.5l10.5 7.6-4 12.4H5.5l-4-12.4z", 7f, 13.1f),
        20 to DieGlyph("20", "M12 1.5l9.1 5.25v10.5L12 22.5l-9.1-5.25V6.75z", 7.2f, 12.4f),
        PERCENT_SIDES to DieGlyph("%", "M12 1.5l10 9.5-10 11.5-10-11.5z", 7.5f, 12.2f),
    )

internal fun dieGlyph(sides: Int): DieGlyph = Glyphs[sides] ?: Glyphs.getValue(PERCENT_SIDES)

/** the outline of a die in the units of its 24 unit box, the caller scales it */
internal fun DrawScope.drawDieOutline(
    glyph: DieGlyph,
    color: Color,
) = drawPath(glyph.path, color, style = Stroke(DIE_STROKE, join = StrokeJoin.Round))

/** a die by its shape with its highest number inside, d4 a triangle with 4 up to d100 with "%" */
@Composable
fun DieIcon(
    sides: Int,
    modifier: Modifier = Modifier,
    tint: Color = AppPalette.GoldBright,
    size: Dp = 20.dp,
) {
    val glyph = dieGlyph(sides)
    val unit = size / DIE_VIEWBOX
    // the number follows the icon and not the font scale of the phone, it has to fit inside the shape
    val textSize = with(LocalDensity.current) { (unit * glyph.textSize).toSp() }
    Box(modifier = modifier.size(size)) {
        Canvas(Modifier.fillMaxSize()) {
            scale(this.size.width / DIE_VIEWBOX, pivot = Offset.Zero) {
                drawDieOutline(glyph, tint)
            }
        }
        Text(
            text = glyph.label,
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .offset(y = unit * (glyph.textCentre - DIE_VIEWBOX / 2)),
            color = tint,
            style = AppText.numeral(textSize, FontWeight.ExtraBold).centeredLine(),
            textAlign = TextAlign.Center,
            softWrap = false,
        )
    }
}
