package com.lyrismet.incadent.feature.campaign.presentation.exchange

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppNoticeBar
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.AppToggleCard
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.RadioOptionRow
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.character_export_contents
import incadent.shared.generated.resources.character_import_apart
import incadent.shared.generated.resources.character_import_namesake
import incadent.shared.generated.resources.character_import_replace
import incadent.shared.generated.resources.character_import_replace_go
import incadent.shared.generated.resources.character_import_same
import incadent.shared.generated.resources.exchange_dest_add
import incadent.shared.generated.resources.exchange_dest_label
import incadent.shared.generated.resources.exchange_dest_new
import incadent.shared.generated.resources.exchange_dest_new_hint
import incadent.shared.generated.resources.exchange_import_file_line
import incadent.shared.generated.resources.exchange_import_go
import incadent.shared.generated.resources.exchange_take_as_mine
import incadent.shared.generated.resources.exchange_take_as_mine_hint
import org.jetbrains.compose.resources.stringResource

/** the one step of a character file: where the character goes and what happens to the one already there */
@Composable
internal fun ColumnScope.CharacterImportStep(state: ImportState) {
    val sink = state.eventSink
    val name = state.campaignTitle
    val character = state.character
    val toCurrent = state.destination == ImportDestination.CURRENT
    ImportFileCard(
        title = stringResource(Res.string.character_export_contents, name),
        description =
            stringResource(Res.string.exchange_import_file_line, state.fileName, fileSizeText(state.fileBytes)),
    )
    FormFieldLabel(stringResource(Res.string.exchange_dest_label))
    state.currentName?.let { campaign ->
        RadioOptionRow(
            title = stringResource(Res.string.exchange_dest_add),
            description = campaign,
            selected = toCurrent,
            onClick = { sink(ImportEvent.DestinationSelected(ImportDestination.CURRENT)) },
        )
    }
    RadioOptionRow(
        title = stringResource(Res.string.exchange_dest_new),
        description = stringResource(Res.string.exchange_dest_new_hint, name),
        selected = !toCurrent,
        onClick = { sink(ImportEvent.DestinationSelected(ImportDestination.NEW)) },
    )
    if (toCurrent && character != null) CurrentCampaignChoices(name, character, sink)
    FormPrimaryButton(
        text =
            stringResource(
                if (toCurrent && character?.replace == true) {
                    Res.string.character_import_replace_go
                } else {
                    Res.string.exchange_import_go
                },
            ),
        onClick = { sink(ImportEvent.PreviewNext) },
        enabled = !toCurrent || character != null,
    )
}

@Composable
private fun ColumnScope.CurrentCampaignChoices(
    name: String,
    character: CharacterImport,
    sink: (ImportEvent) -> Unit,
) {
    if (character.match != CharacterMatch.NEW) {
        AppNoticeBar(tint = AppPalette.Gold) {
            Text(
                text =
                    stringResource(
                        if (character.match == CharacterMatch.SAME) {
                            Res.string.character_import_same
                        } else {
                            Res.string.character_import_namesake
                        },
                    ),
                color = AppPalette.TextDescription,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    if (character.match == CharacterMatch.NAMESAKE) {
        AppSegmentedTabs(
            tabs =
                listOf(
                    SegmentedTab(false, stringResource(Res.string.character_import_apart)),
                    SegmentedTab(true, stringResource(Res.string.character_import_replace)),
                ),
            selected = character.replace,
            onSelect = { sink(ImportEvent.CharacterReplaceChosen(it)) },
            containerBackground = AppPalette.Background,
        )
    }
    if (!character.ownCopy) {
        AppToggleCard(
            title = stringResource(Res.string.exchange_take_as_mine, name),
            hint = stringResource(Res.string.exchange_take_as_mine_hint),
            checked = character.takeAsMine,
            onToggle = { sink(ImportEvent.CharacterMineToggled(!character.takeAsMine)) },
        )
    }
}
