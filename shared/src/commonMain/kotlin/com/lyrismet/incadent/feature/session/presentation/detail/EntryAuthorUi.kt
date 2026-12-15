package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.dashedBorder
import com.lyrismet.incadent.feature.campaign.domain.PLAYER_COLORS
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.action_edit
import incadent.shared.generated.resources.session_edit_by_format
import incadent.shared.generated.resources.session_entry_edited_label
import org.jetbrains.compose.resources.stringResource

private const val LOCK_BODY_TOP = 0.42f
private const val LOCK_BODY_HEIGHT = 0.58f

// "правка: Имя" opens the sheet of the last edit, an edit of the author's own is the plain "изм."
@Composable
internal fun EntryEditMark(
    entry: SessionEntryItem,
    inRoom: Boolean,
    onLastEditClick: () -> Unit,
) {
    val editor = entry.authorship.editorName
    when {
        editor != null ->
            Text(
                stringResource(Res.string.session_edit_by_format, editor),
                fontSize = AppFontSize.Tiny,
                color = AppPalette.TextSecondary,
                modifier = Modifier.padding(top = 2.dp).clickable(onClick = onLastEditClick),
            )
        inRoom && entry.edited ->
            Text(
                stringResource(Res.string.session_entry_edited_label),
                fontSize = AppFontSize.Tiny,
                color = AppPalette.TextSecondary,
                modifier = Modifier.padding(top = 2.dp),
            )
    }
}

// a note its author closed for edits, dashed with a lock, a tap says why nothing opens
@Composable
internal fun ClosedEditButton(onClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .dashedBorder(AppPalette.BorderHover, cornerRadius = 20.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LockGlyph(AppPalette.TextTertiary)
        Text(stringResource(Res.string.action_edit), fontSize = AppFontSize.Small, color = AppPalette.TextTertiary)
    }
}

@Composable
private fun LockGlyph(color: Color) {
    Canvas(Modifier.size(width = 11.dp, height = 13.dp)) {
        val stroke = 1.5.dp.toPx()
        drawArc(
            color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(stroke, stroke / 2),
            size = Size(size.width - 2 * stroke, size.width - 2 * stroke),
            style = Stroke(stroke),
        )
        drawRoundRect(
            color,
            Offset(0f, size.height * LOCK_BODY_TOP),
            Size(size.width, size.height * LOCK_BODY_HEIGHT),
            CornerRadius(2.dp.toPx()),
        )
    }
}

/** the color a player's name and notes are told by, one per [PLAYER_COLORS] */
internal fun playerColor(index: Int): Color =
    listOf(
        AppPalette.EmeraldBright,
        AppPalette.Azure,
        AppPalette.Warm,
        AppPalette.Parchment,
        AppPalette.MaroonBright,
        AppPalette.Party,
    )[index.mod(PLAYER_COLORS)]

// in a room the author's name heads the notes they wrote in a row, across the whole width
@Composable
internal fun EntryAuthorLine(
    name: String,
    color: Int,
) {
    Text(
        name,
        fontSize = AppFontSize.Tiny,
        fontWeight = FontWeight.SemiBold,
        color = playerColor(color),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 4.dp),
    )
}
