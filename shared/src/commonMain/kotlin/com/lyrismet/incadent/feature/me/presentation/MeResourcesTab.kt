package com.lyrismet.incadent.feature.me.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppSectionTitleHint
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.feature.me.domain.isDown
import com.lyrismet.incadent.feature.me.presentation.vitals.ResourceLines
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.me_help_resources_body
import incadent.shared.generated.resources.me_help_resources_title
import incadent.shared.generated.resources.me_resources_add
import incadent.shared.generated.resources.me_resources_empty_body
import incadent.shared.generated.resources.me_resources_empty_title
import incadent.shared.generated.resources.me_resources_rest_note
import incadent.shared.generated.resources.me_resources_template
import incadent.shared.generated.resources.me_resources_title
import org.jetbrains.compose.resources.stringResource

/** draws the counters of the character as lines with pips, nothing about how they are stored */
@Composable
internal fun MeResourcesTab(
    character: MeCharacter,
    listState: LazyListState,
    onEvent: (MeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val send = { event: CounterEvent -> onEvent(MeEvent.Counters(event)) }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (character.vitals.isDown) item { MeDeathSaves(character, onEvent) }
        if (character.resources.isEmpty()) {
            item { EmptyResources() }
        } else {
            item { ResourcesHeader() }
            item {
                ResourceLines(
                    character.resources,
                    onCellPress = { id, index -> send(CounterEvent.CellPressed(id, index)) },
                    onHold = { send(CounterEvent.PipHeld(it)) },
                )
            }
        }
        if (!character.readOnly) {
            item { AddButtons(send) }
        }
        item {
            Text(
                stringResource(Res.string.me_resources_rest_note),
                style = AppText.footnote,
                color = AppPalette.TextSecondary,
            )
        }
    }
}

@Composable
private fun ResourcesHeader() {
    AppSectionTitleHint(
        stringResource(Res.string.me_resources_title),
        helpTitle = stringResource(Res.string.me_help_resources_title),
        helpBody = stringResource(Res.string.me_help_resources_body),
    )
}

@Composable
private fun EmptyResources() {
    MeEmptyState(
        stringResource(Res.string.me_resources_empty_title),
        stringResource(Res.string.me_resources_empty_body),
        Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun AddButtons(send: (CounterEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppButton(
            text = stringResource(Res.string.me_resources_add),
            onClick = { send(CounterEvent.ResourceAdded) },
            modifier = Modifier.weight(1f),
            tone = ButtonTone.Neutral,
            height = 48.dp,
        )
        AppButton(
            text = stringResource(Res.string.me_resources_template),
            onClick = { send(CounterEvent.TemplatesRequested) },
            modifier = Modifier.weight(1f),
            tone = ButtonTone.Neutral,
            height = 48.dp,
        )
    }
}
