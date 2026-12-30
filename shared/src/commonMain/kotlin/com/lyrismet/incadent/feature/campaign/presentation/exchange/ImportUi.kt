package com.lyrismet.incadent.feature.campaign.presentation.exchange

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppSpacing
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ConfirmationDialog
import com.lyrismet.incadent.core.designsystem.component.DiscardChangesDialog
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.ImportIcon
import com.lyrismet.incadent.core.designsystem.component.RadioOptionRow
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.file.rememberFilePicker
import com.lyrismet.incadent.feature.campaign.domain.model.NewerFile
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.character_import_done
import incadent.shared.generated.resources.character_import_overline
import incadent.shared.generated.resources.exchange_compare_title
import incadent.shared.generated.resources.exchange_dest_add
import incadent.shared.generated.resources.exchange_dest_add_hint
import incadent.shared.generated.resources.exchange_dest_label
import incadent.shared.generated.resources.exchange_dest_new
import incadent.shared.generated.resources.exchange_dest_new_hint
import incadent.shared.generated.resources.exchange_discard_text
import incadent.shared.generated.resources.exchange_error_title
import incadent.shared.generated.resources.exchange_import_campaign_title
import incadent.shared.generated.resources.exchange_import_campaign_untitled
import incadent.shared.generated.resources.exchange_import_done_toast
import incadent.shared.generated.resources.exchange_import_file_line
import incadent.shared.generated.resources.exchange_import_go
import incadent.shared.generated.resources.exchange_import_info
import incadent.shared.generated.resources.exchange_import_overline
import incadent.shared.generated.resources.exchange_import_pick_title
import incadent.shared.generated.resources.exchange_import_reading
import incadent.shared.generated.resources.exchange_import_with_photos
import incadent.shared.generated.resources.exchange_import_without_photos
import incadent.shared.generated.resources.exchange_items_from
import incadent.shared.generated.resources.exchange_items_title
import incadent.shared.generated.resources.exchange_newer_back
import incadent.shared.generated.resources.exchange_newer_continue
import incadent.shared.generated.resources.exchange_newer_skipped
import incadent.shared.generated.resources.exchange_newer_text
import incadent.shared.generated.resources.exchange_newer_title
import incadent.shared.generated.resources.exchange_next
import incadent.shared.generated.resources.exchange_next_format
import incadent.shared.generated.resources.exchange_records_count
import incadent.shared.generated.resources.exchange_sessions_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** shows the import as a bottom sheet over the app, one step at a time, each with a way back or out */
@Composable
fun ImportUi(
    state: ImportState,
    modifier: Modifier = Modifier,
) {
    val sink = state.eventSink
    val pickFile = rememberFilePicker { sink(ImportEvent.FilePicked(it)) }
    AppBottomSheet(
        onDismissRequest = { sink(ImportEvent.CloseRequested) },
        modifier = modifier,
        // the sheet stays up under the prompt instead of hiding first
        onBlockedDismiss = if (state.guardsClosing) ({ sink(ImportEvent.CloseRequested) }) else null,
    ) {
        AppSheetColumn(spacing = 12.dp, scroll = true, header = {
            AppSheetHeader(
                overline =
                    stringResource(
                        if (state.characterFile) {
                            Res.string.character_import_overline
                        } else {
                            Res.string.exchange_import_overline
                        },
                    ),
                title = stepTitle(state),
                onClose = { sink(ImportEvent.CloseRequested) },
            )
        }) {
            when (val step = state.step) {
                ImportStep.Reading, ImportStep.Working -> Note(stringResource(Res.string.exchange_import_reading))
                is ImportStep.Failed -> FailedStep(step.failure, onOtherFile = pickFile)
                ImportStep.Preview -> if (state.characterFile) CharacterImportStep(state) else PreviewStep(state)
                ImportStep.Items -> ItemsStep(state)
                ImportStep.Compare -> CompareStep(state)
                is ImportStep.Done ->
                    DoneStep(
                        text =
                            if (state.characterFile) {
                                stringResource(Res.string.character_import_done)
                            } else {
                                pluralStringResource(
                                    Res.plurals.exchange_import_done_toast,
                                    step.records,
                                    step.records,
                                )
                            },
                    ) { sink(ImportEvent.Closed) }
            }
        }
    }
    state.newerPrompt?.let { NewerFilePrompt(it, sink) }
    if (state.leavePromptVisible) {
        DiscardChangesDialog(
            text = stringResource(Res.string.exchange_discard_text),
            onStay = { sink(ImportEvent.LeaveCancelled) },
            onLeave = { sink(ImportEvent.Closed) },
        )
    }
}

@Composable
private fun stepTitle(state: ImportState): String =
    when (state.step) {
        ImportStep.Reading, ImportStep.Working -> stringResource(Res.string.exchange_import_pick_title)
        is ImportStep.Failed -> stringResource(Res.string.exchange_error_title)
        ImportStep.Preview ->
            when {
                state.campaignTitle.isBlank() -> stringResource(Res.string.exchange_import_campaign_untitled)
                state.characterFile -> state.campaignTitle
                else -> stringResource(Res.string.exchange_import_campaign_title, state.campaignTitle)
            }
        ImportStep.Items -> stringResource(Res.string.exchange_items_title)
        ImportStep.Compare -> stringResource(Res.string.exchange_compare_title)
        is ImportStep.Done ->
            if (state.characterFile) state.campaignTitle else stringResource(Res.string.exchange_import_overline)
    }

@Composable
private fun PreviewStep(state: ImportState) {
    val sink = state.eventSink
    ImportInfoCard(state)
    FormFieldLabel(stringResource(Res.string.exchange_dest_label))
    RadioOptionRow(
        title = stringResource(Res.string.exchange_dest_new),
        description =
            stringResource(
                Res.string.exchange_dest_new_hint,
                state.campaignTitle.ifBlank {
                    stringResource(Res.string.exchange_import_campaign_untitled)
                },
            ),
        selected = state.destination == ImportDestination.NEW,
        onClick = { sink(ImportEvent.DestinationSelected(ImportDestination.NEW)) },
    )
    state.currentName?.let { name ->
        RadioOptionRow(
            title = stringResource(Res.string.exchange_dest_add),
            description = stringResource(Res.string.exchange_dest_add_hint, name),
            selected = state.destination == ImportDestination.CURRENT,
            onClick = { sink(ImportEvent.DestinationSelected(ImportDestination.CURRENT)) },
        )
    }
    FormPrimaryButton(
        text =
            stringResource(
                if (state.destination ==
                    ImportDestination.NEW
                ) {
                    Res.string.exchange_import_go
                } else {
                    Res.string.exchange_next
                },
            ),
        onClick = { sink(ImportEvent.PreviewNext) },
    )
}

@Composable
private fun ImportInfoCard(state: ImportState) {
    ImportFileCard(
        title =
            stringResource(
                Res.string.exchange_import_info,
                pluralStringResource(Res.plurals.exchange_records_count, state.recordCount, state.recordCount),
                pluralStringResource(Res.plurals.exchange_sessions_count, state.sessionCount, state.sessionCount),
                stringResource(
                    if (state.fileHasPhotos) {
                        Res.string.exchange_import_with_photos
                    } else {
                        Res.string.exchange_import_without_photos
                    },
                ),
            ),
        description =
            stringResource(Res.string.exchange_import_file_line, state.fileName, fileSizeText(state.fileBytes)),
    )
}

/** what is in the file, and its name and size below */
@Composable
internal fun ImportFileCard(
    title: String,
    description: String,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(AppShapes.Card, AppPalette.Background, AppPalette.BorderSubtle)
                .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(text = title, color = AppPalette.TextHeading, style = MaterialTheme.typography.titleSmall)
        Text(
            text = description,
            modifier = Modifier.padding(top = AppSpacing.TitleDescription),
            color = AppPalette.TextSecondary,
            style = AppText.description,
        )
    }
}

@Composable
private fun ItemsStep(state: ImportState) {
    val sink = state.eventSink
    Text(
        text =
            stringResource(
                Res.string.exchange_items_from,
                state.campaignTitle.ifBlank {
                    state.fileName
                },
                state.currentName.orEmpty(),
            ),
        color = AppPalette.TextSecondary,
        style = MaterialTheme.typography.bodySmall,
    )
    state.pick?.let { view -> ExchangePickSection(view, onEvent = { sink(ImportEvent.Pick(it)) }) }
    if (state.fileHasPhotos) {
        ExchangePhotosCard(photos = state.photos, estimate = null, onToggle = {
            sink(ImportEvent.PhotosToggled)
        })
    }
    FormPrimaryButton(
        text =
            stringResource(
                Res.string.exchange_next_format,
                pluralStringResource(Res.plurals.exchange_records_count, state.pickRecordCount, state.pickRecordCount),
            ),
        onClick = { sink(ImportEvent.ItemsNext) },
        enabled = state.canTakeSelection,
    )
    BackLink { sink(ImportEvent.Back) }
}

@Composable
private fun NewerFilePrompt(
    newer: NewerFile,
    sink: (ImportEvent) -> Unit,
) {
    ConfirmationDialog(
        title = stringResource(Res.string.exchange_newer_title),
        text =
            stringResource(Res.string.exchange_newer_text, newer.fileVersion, newer.appVersion) +
                if (newer.skipped > 0) {
                    " " + stringResource(Res.string.exchange_newer_skipped, newer.skipped)
                } else {
                    ""
                },
        onConfirm = { sink(ImportEvent.NewerAnswered(proceed = true)) },
        onDismiss = { sink(ImportEvent.NewerAnswered(proceed = false)) },
        confirmLabel = stringResource(Res.string.exchange_newer_continue),
        dismissLabel = stringResource(Res.string.exchange_newer_back),
        confirmTone = ButtonTone.Gold,
        icon = ImportIcon,
        accent = AppPalette.Gold,
        accentBright = AppPalette.GoldBright,
    )
}
