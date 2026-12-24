package com.lyrismet.incadent.feature.mention.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowOverflow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.feature.codex.presentation.summary.EntityRef
import com.lyrismet.incadent.feature.mention.domain.MentionSegment

private const val MATCH_ALPHA = 0.28f

/** whether [segments] hold a mention token, a plain note needs no chips */
fun List<MentionSegment>.hasMention(): Boolean = any { it is MentionSegment.Mention }

/**
 * a note with its mentions drawn as chips, wrapped word by word so a chip never sits alone on a line. [highlight] gives
 * the parts of a word or of a chip's name to mark as found, a null [onEntityClick] leaves the taps to the row around it
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MentionText(
    segments: List<MentionSegment>,
    style: TextStyle,
    color: Color,
    onEntityClick: ((EntityRef) -> Unit)?,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: FlowRowOverflow = FlowRowOverflow.Clip,
    highlight: (String) -> List<IntRange> = { emptyList() },
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        maxLines = maxLines,
        overflow = overflow,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MentionSegment.Text -> PlainWords(segment.text, style, color, highlight)
                is MentionSegment.AutoMatch -> PlainWords(segment.text, style, color, highlight)
                is MentionSegment.Mention -> {
                    val chip = segment.entity.toChipItem().copy(quantity = segment.quantity)
                    MentionChip(
                        item = chip,
                        onClick = chip.entityRef?.let { ref -> onEntityClick?.let { click -> { click(ref) } } },
                        modifier =
                            if (highlight(chip.label).isEmpty()) {
                                Modifier
                            } else {
                                Modifier.background(
                                    chip.color.foreground.copy(alpha = MATCH_ALPHA),
                                    AppShapes.Badge,
                                )
                            },
                        fontSize = AppFontSize.Medium,
                        glyphSize = 13.dp,
                        glyphGap = 4.dp,
                        lineHeightFactor = 1.5f,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlainWords(
    text: String,
    style: TextStyle,
    color: Color,
    highlight: (String) -> List<IntRange>,
) {
    text.split('\n').forEachIndexed { lineIndex, line ->
        // a full-width empty item forces the flow onto a fresh line for each newline in the note
        if (lineIndex > 0) Spacer(Modifier.fillMaxWidth())
        line.split(' ').forEach { word ->
            if (word.isNotEmpty()) Text(word.marked(highlight(word)), style = style, color = color)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun String.marked(ranges: List<IntRange>): AnnotatedString {
    val found = SpanStyle(color = AppPalette.TextHeading, background = AppPalette.GoldBright.copy(alpha = MATCH_ALPHA))
    return AnnotatedString(this, ranges.map { AnnotatedString.Range(found, it.first, it.last + 1) })
}
