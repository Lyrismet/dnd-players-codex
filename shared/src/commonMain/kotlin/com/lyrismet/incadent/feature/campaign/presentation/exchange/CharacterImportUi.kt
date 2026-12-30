package com.lyrismet.incadent.feature.campaign.presentation.exchange

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppNoticeBar
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.AppToggleCard
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.character_export_contents
import incadent.shared.generated.resources.character_import_apart
import incadent.shared.generated.resources.character_import_namesake
import incadent.shared.generated.resources.character_import_new_campaign
import incadent.shared.generated.resources.character_import_replace
import incadent.shared.generated.resources.character_import_replace_go
import incadent.shared.generated.resources.character_import_same
import incadent.shared.generated.resources.exchange_import_file_line
import incadent.shared.generated.resources.exchange_import_go
import incadent.shared.generated.resources.exchange_take_as_mine
import incadent.shared.generated.resources.exchange_take_as_mine_hint
import org.jetbrains.compose.resources.stringResource

/** the one step of a character file, it goes to the open campaign and only without one makes a new campaign */
@Composable
internal fun ColumnScope.CharacterImportStep(state: ImportState) {
    val sink = state.eventSink
    val name = state.campaignTitle
    val character = state.character
    val toCurrent = state.destination == ImportDestination.CURRENT
    // the cards stand closer to each other than to the button
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ImportFileCard(
            title = stringResource(Res.string.character_export_contents, name),
            description =
                stringResource(Res.string.exchange_import_file_line, state.fileName, fileSizeText(state.fileBytes)),
        )
        if (toCurrent) {
            character?.let { CurrentCampaignChoices(name, it, sink) }
        } else {
            CharacterNotice(stringResource(Res.string.character_import_new_campaign, name))
        }
    }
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
        modifier = Modifier.padding(top = 4.dp),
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
        CharacterNotice(
            stringResource(
                if (character.match == CharacterMatch.SAME) {
                    Res.string.character_import_same
                } else {
                    Res.string.character_import_namesake
                },
            ),
        )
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

@Composable
private fun CharacterNotice(text: String) {
    AppNoticeBar(tint = AppPalette.Gold) {
        Text(text = text, color = AppPalette.TextDescription, style = MaterialTheme.typography.bodySmall)
    }
}
