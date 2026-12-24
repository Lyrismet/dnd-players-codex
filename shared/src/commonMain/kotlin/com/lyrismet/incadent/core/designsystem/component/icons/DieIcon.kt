package com.lyrismet.incadent.core.designsystem.component.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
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

private const val VIEWBOX = 24f
private const val STROKE = 1.6f
private const val PERCENT_SIDES = 100

// outline, number size and the number's vertical centre in the 24 unit box of the mockup's set (block 9a)
private class DieGlyph(
    val path: String,
    val textSize: Float,
    val textCentre: Float,
)

private val Glyphs =
    mapOf(
        4 to DieGlyph("M12 2.5l10 18H2z", 7.5f, 13.9f),
        6 to DieGlyph("M4 4h16v16H4z", 9f, 12.2f),
        8 to DieGlyph("M12 1.5l10.5 10.5L12 22.5 1.5 12z", 8f, 12.3f),
        10 to DieGlyph("M12 1.5l10 9.5-10 11.5-10-11.5z", 6.6f, 12.2f),
        12 to DieGlyph("M12 1.5l10.5 7.6-4 12.4H5.5l-4-12.4z", 7f, 13.1f),
        20 to DieGlyph("M12 1.5l9.1 5.25v10.5L12 22.5l-9.1-5.25V6.75z", 7.2f, 12.4f),
        PERCENT_SIDES to DieGlyph("M12 1.5l10 9.5-10 11.5-10-11.5z", 7.5f, 12.2f),
    )

/** a die by its shape with its highest number inside, d4 a triangle with 4 up to d100 with "%" */
@Composable
fun DieIcon(
    sides: Int,
    modifier: Modifier = Modifier,
    tint: Color = AppPalette.GoldBright,
    size: Dp = 20.dp,
) {
    val glyph = Glyphs[sides] ?: Glyphs.getValue(PERCENT_SIDES)
    val path = remember(glyph) { PathParser().parsePathString(glyph.path).toPath() }
    val unit = size / VIEWBOX
    // the number follows the icon and not the font scale of the phone, it has to fit inside the shape
    val textSize = with(LocalDensity.current) { (unit * glyph.textSize).toSp() }
    Box(modifier = modifier.size(size)) {
        Canvas(Modifier.fillMaxSize()) {
            scale(this.size.width / VIEWBOX, pivot = Offset.Zero) {
                drawPath(path, tint, style = Stroke(width = STROKE, join = StrokeJoin.Round))
            }
        }
        Text(
            text = if (sides == PERCENT_SIDES) "%" else sides.toString(),
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .offset(y = unit * (glyph.textCentre - VIEWBOX / 2)),
            color = tint,
            style = AppText.numeral(textSize, FontWeight.ExtraBold).centeredLine(),
            textAlign = TextAlign.Center,
            softWrap = false,
        )
    }
}
