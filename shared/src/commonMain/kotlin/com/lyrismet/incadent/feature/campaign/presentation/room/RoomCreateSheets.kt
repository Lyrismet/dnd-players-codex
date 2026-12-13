package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.FormTextField
import com.lyrismet.incadent.core.designsystem.component.RadioOptionRow
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.interFontFamily
import com.lyrismet.incadent.core.file.rememberTextSharing
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_code_copied
import incadent.shared.generated.resources.room_code_copy
import incadent.shared.generated.resources.room_code_days
import incadent.shared.generated.resources.room_code_label
import incadent.shared.generated.resources.room_code_share
import incadent.shared.generated.resources.room_create_busy
import incadent.shared.generated.resources.room_create_button
import incadent.shared.generated.resources.room_create_copy_hint
import incadent.shared.generated.resources.room_create_empty
import incadent.shared.generated.resources.room_create_empty_hint
import incadent.shared.generated.resources.room_create_failed
import incadent.shared.generated.resources.room_create_from_campaign
import incadent.shared.generated.resources.room_create_name_label
import incadent.shared.generated.resources.room_create_name_placeholder
import incadent.shared.generated.resources.room_create_overline
import incadent.shared.generated.resources.room_create_room_name_label
import incadent.shared.generated.resources.room_create_source_label
import incadent.shared.generated.resources.room_create_title
import incadent.shared.generated.resources.room_created_text
import incadent.shared.generated.resources.room_created_title
import incadent.shared.generated.resources.room_offline
import incadent.shared.generated.resources.room_open_room
import incadent.shared.generated.resources.room_share_text
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CreateContent(
    sheet: RoomSheet.Create,
    onEvent: (RoomEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppSheetColumn(modifier, spacing = 14.dp, scroll = true, header = {
        AppSheetHeader(
            title = stringResource(Res.string.room_create_title),
            overline = stringResource(Res.string.room_create_overline),
            onClose = { onEvent(RoomEvent.Dismissed) },
        )
    }) {
        AppSegmentedTabs(
            tabs =
                listOf(
                    SegmentedTab(false, stringResource(Res.string.room_create_empty)),
                    SegmentedTab(true, stringResource(Res.string.room_create_from_campaign)),
                ),
            selected = sheet.fromCampaign,
            onSelect = { onEvent(RoomEvent.CreateModeSelected(it)) },
            itemHeight = 40.dp,
        )
        if (sheet.fromCampaign) CreateSources(sheet, onEvent)
        val nameLabel =
            if (sheet.fromCampaign) Res.string.room_create_room_name_label else Res.string.room_create_name_label
        FormTextField(
            label = stringResource(nameLabel),
            value = sheet.name,
            onChange = { onEvent(RoomEvent.CreateNameChanged(it)) },
            placeholder = stringResource(Res.string.room_create_name_placeholder),
            required = true,
        )
        CreateNote(sheet)
        sheet.error?.let {
            val error = if (it == CreateError.OFFLINE) Res.string.room_offline else Res.string.room_create_failed
            ErrorLine(stringResource(error))
        }
        FormPrimaryButton(
            text = stringResource(if (sheet.busy) Res.string.room_create_busy else Res.string.room_create_button),
            onClick = { onEvent(RoomEvent.CreateConfirmed) },
            enabled = sheet.canCreate,
        )
    }
}

@Composable
private fun CreateSources(
    sheet: RoomSheet.Create,
    onEvent: (RoomEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FormFieldLabel(
            text = stringResource(Res.string.room_create_source_label),
            color = AppPalette.TextSecondary,
            fontSize = AppFontSize.Caption,
        )
        sheet.sources.forEach { source ->
            RadioOptionRow(
                title = source.name,
                description = source.subtitle,
                selected = source.id == sheet.sourceId,
                onClick = { onEvent(RoomEvent.CreateSourceSelected(source.id)) },
            )
        }
    }
}

@Composable
private fun CreateNote(sheet: RoomSheet.Create) {
    val sourceName = sheet.sources.firstOrNull { it.id == sheet.sourceId }?.name
    if (!sheet.fromCampaign) {
        RoomNote(stringResource(Res.string.room_create_empty_hint), framed = false)
    } else if (sourceName != null) {
        RoomNote(stringResource(Res.string.room_create_copy_hint, sourceName), framed = true)
    }
}

@Composable
internal fun CreatedContent(
    sheet: RoomSheet.Created,
    onEvent: (RoomEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION") // ClipEntry has no common text factory, AppCopyButton does the same
    val clipboard = LocalClipboardManager.current
    val share = rememberTextSharing()
    val shareText = stringResource(Res.string.room_share_text, sheet.code)
    AppSheetColumn(modifier, spacing = 14.dp, header = {
        AppSheetHeader(
            title = stringResource(Res.string.room_created_title),
            overline = sheet.name,
            intro = stringResource(Res.string.room_created_text),
            onClose = { onEvent(RoomEvent.Dismissed) },
        )
    }) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .appCard(AppShapes.Card, AppPalette.Background, AppPalette.BorderSubtle)
                    .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            InviteCode(sheet)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CopyCodeButton({ clipboard.setText(AnnotatedString(sheet.code)) }, Modifier.weight(1f))
                AppButton(
                    text = stringResource(Res.string.room_code_share),
                    onClick = { share(shareText) },
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.Solid,
                    size = ButtonSize.Large,
                )
            }
        }
        AppButton(
            text = stringResource(Res.string.room_open_room),
            onClick = { onEvent(RoomEvent.OpenCreatedClicked) },
            modifier = Modifier.fillMaxWidth(),
            tone = ButtonTone.Neutral,
            variant = ButtonVariant.Ghost,
            size = ButtonSize.Large,
        )
    }
}

@Composable
private fun InviteCode(sheet: RoomSheet.Created) {
    Column {
        FormFieldLabel(
            text = stringResource(Res.string.room_code_label),
            color = AppPalette.TextSecondary,
            fontSize = AppFontSize.Caption,
        )
        CodeText(sheet.code)
        CodeDays(sheet.daysLeft)
    }
}

@Composable
internal fun CodeText(
    code: String,
    struck: Boolean = false,
) {
    Text(
        text = code.chunked(CODE_HALF).joinToString(" "),
        style =
            TextStyle(
                fontFamily = interFontFamily(),
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                letterSpacing = 0.12.em,
                textDecoration = if (struck) TextDecoration.LineThrough else null,
            ),
        color = if (struck) AppPalette.TextSecondary else AppPalette.TextHeading,
    )
}

@Composable
internal fun CodeDays(days: Int) {
    Text(
        text = pluralStringResource(Res.plurals.room_code_days, days, days),
        style = MaterialTheme.typography.bodySmall,
        color = AppPalette.TextSecondary,
    )
}

// the label turns to "Скопировано" for a moment, a toast would fall behind the sheet
@Composable
internal fun CopyCodeButton(
    copy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copied = remember { mutableStateOf(false) }
    LaunchedEffect(copied.value) {
        if (copied.value) {
            delay(COPIED_MILLIS)
            copied.value = false
        }
    }
    AppButton(
        text = stringResource(if (copied.value) Res.string.room_code_copied else Res.string.room_code_copy),
        onClick = {
            copy()
            copied.value = true
        },
        modifier = modifier,
        tone = ButtonTone.Neutral,
        variant = ButtonVariant.Ghost,
        size = ButtonSize.Large,
    )
}

private const val COPIED_MILLIS = 2000L
