package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.feature.session.domain.DiffPart
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.session_edit_locked
import incadent.shared.generated.resources.session_edit_now
import incadent.shared.generated.resources.session_edit_revert
import incadent.shared.generated.resources.session_edit_sheet_overline
import incadent.shared.generated.resources.session_edit_sheet_title
import incadent.shared.generated.resources.session_edit_was
import incadent.shared.generated.resources.session_remote_edit_continue
import incadent.shared.generated.resources.session_remote_edit_hint
import org.jetbrains.compose.resources.stringResource

/** the note as it is and as it was before the last edit, added words green and removed ones struck through */
@Composable
internal fun LastEditSheet(
    sheet: LastEditSheetState,
    eventSink: (SessionDetailEvent) -> Unit,
) {
    val dismiss = { eventSink(SessionDetailEvent.LastEditDismissed) }
    AppBottomSheet(onDismissRequest = dismiss) {
        AppSheetColumn(spacing = 12.dp, scroll = true, header = {
            AppSheetHeader(
                title = stringResource(Res.string.session_edit_sheet_title),
                onClose = dismiss,
                overline = stringResource(Res.string.session_edit_sheet_overline, sheet.timeLabel),
                overlineColor = AppPalette.Gold,
                closeSize = 32.dp,
            )
        }) {
            VersionCard(
                stringResource(Res.string.session_edit_now),
                sheet.editorName,
                sheet.now,
                AppPalette.EmeraldBright,
                false,
                true,
            )
            VersionCard(
                stringResource(Res.string.session_edit_was),
                sheet.authorName,
                sheet.was,
                AppPalette.MaroonBright,
                true,
                false,
            )
            if (sheet.whileEditing) {
                Text(
                    stringResource(Res.string.session_remote_edit_hint),
                    fontSize = AppFontSize.Small,
                    color = AppPalette.TextSecondary,
                )
                AppButton(
                    text = stringResource(Res.string.session_remote_edit_continue),
                    onClick = dismiss,
                    variant = ButtonVariant.Solid,
                    size = ButtonSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (sheet.canRevert) {
                AppButton(
                    text = stringResource(Res.string.session_edit_revert),
                    onClick = { eventSink(SessionDetailEvent.LastEditRevertClicked) },
                    size = ButtonSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    stringResource(Res.string.session_edit_locked),
                    fontSize = AppFontSize.Small,
                    color = AppPalette.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun VersionCard(
    label: String,
    who: String,
    parts: List<DiffPart>,
    markColor: Color,
    struck: Boolean,
    current: Boolean,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(border = if (current) AppPalette.Gold.copy(alpha = 0.5f) else AppPalette.BorderSubtle)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // the overline takes the whole row, the name sits in its trailing slot so it keeps its width
        SectionOverline(
            label,
            modifier = Modifier.fillMaxWidth(),
            color = if (current) AppPalette.Gold else AppPalette.TextSecondary,
            trailingContent = { Text(who, fontSize = AppFontSize.Small, color = AppPalette.TextSecondary) },
        )
        Text(
            buildAnnotatedString {
                parts.forEach { part ->
                    if (part.changed) {
                        val style =
                            SpanStyle(
                                color = markColor,
                                textDecoration = if (struck) TextDecoration.LineThrough else null,
                            )
                        withStyle(style) { append(part.text) }
                    } else {
                        append(part.text)
                    }
                }
            },
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            fontSize = AppFontSize.Medium,
            color = AppPalette.TextPrimary,
        )
    }
}
