package com.lyrismet.incadent.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** the line heights the design repeats, so a screen never declares its own */
object AppLineHeight {
    /** the line of a row's name and of the line under it: they sit on a 20 line so rows keep their rhythm */
    val Row = 20.sp

    /** the line of a description under a title, tighter than [Row] so a wrapped description reads as one block */
    val Description = 16.sp
}

/** the spacings the design repeats between text blocks */
object AppSpacing {
    /** between a title and the description under it, the same in every card, row, banner and option */
    val TitleDescription = 4.dp
}

/**
 * the text roles the mockup repeats beyond what the Material slots already name (labelLarge 13/600 is the standard
 * label, bodyMedium 13 the paragraph, bodySmall 12 the hint). Each is a slot plus the mockup's own size.
 */
object AppText {
    /** the primary call to action - 15/700 */
    val action: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.labelLarge.copy(fontSize = AppFontSize.Large, fontWeight = FontWeight.Bold)

    /** a toast or a hint bar - 13 on an 18 line */
    val notice: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.Body, lineHeight = 18.sp)

    /** the small note under a card or a list - 12.5 on a 17 line */
    val footnote: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.CaptionPlus, lineHeight = 17.sp)

    /** "изм.", tab-bar and tip lines - 11 regular */
    val caption: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.Caption)

    /** the tracked all-caps label above a form field or a card block - 10 / 0.14em */
    val fieldOverline: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.labelSmall.copy(fontSize = AppFontSize.Tiny, letterSpacing = 0.14.em)

    /** [fieldOverline] in semibold, the caption of a block that carries its own colour - 10 / 600 / 0.14em */
    val fieldOverlineStrong: TextStyle
        @Composable @ReadOnlyComposable
        get() = fieldOverline.copy(fontWeight = FontWeight.SemiBold)

    /** the name in a row or a card, with the line under it set by [rowSubtitle] - 14.5/600 on a 20 line */
    val rowTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() =
            MaterialTheme.typography.bodyLarge.copy(
                fontSize = AppFontSize.MediumPlus,
                fontWeight = FontWeight.SemiBold,
                lineHeight = AppLineHeight.Row,
            )

    /** the line under a row's name - 12 regular on a 20 line */
    val rowSubtitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.Small, lineHeight = AppLineHeight.Row)

    /** the description under a title (a card, a row, a banner, an option, a toggle) - 12 on a 16 line */
    val description: TextStyle
        @Composable @ReadOnlyComposable
        get() =
            MaterialTheme.typography.bodySmall.copy(
                fontSize = AppFontSize.Small,
                lineHeight = AppLineHeight.Description,
            )

    /** a short note in a sheet or a panel - 11.5 on a 20 line */
    val rowNote: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.Caption, lineHeight = AppLineHeight.Row)
}

/** the big figures of a character sheet in Inter with lining tabular digits, so a zero never looks like an O */
@Composable
@ReadOnlyComposable
fun AppText.numeral(
    size: TextUnit,
    weight: FontWeight = FontWeight.Bold,
): TextStyle =
    MaterialTheme.typography.bodyLarge.copy(
        fontSize = size,
        fontWeight = weight,
        fontFeatureSettings = "lnum, tnum",
        letterSpacing = (-0.01).em,
    )

/** the line trimmed evenly above and below the glyphs, so a label sits at the true centre of its box */
fun TextStyle.centeredLine(): TextStyle =
    copy(
        lineHeight = fontSize * CENTERED_LINE_RATIO,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    )

private const val CENTERED_LINE_RATIO = 1.2f
