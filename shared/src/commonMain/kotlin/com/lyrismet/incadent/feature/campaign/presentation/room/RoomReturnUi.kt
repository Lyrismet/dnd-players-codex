package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppTitleSubtitle
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.file.rememberFilePicker
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_return_attach
import incadent.shared.generated.resources.room_return_bare
import incadent.shared.generated.resources.room_return_bare_hint
import incadent.shared.generated.resources.room_return_file_wrong
import incadent.shared.generated.resources.room_return_load
import incadent.shared.generated.resources.room_return_load_hint
import incadent.shared.generated.resources.room_return_new
import incadent.shared.generated.resources.room_return_new_hint
import incadent.shared.generated.resources.room_return_no_file
import incadent.shared.generated.resources.room_return_no_file_hint
import incadent.shared.generated.resources.room_return_no_file_text
import incadent.shared.generated.resources.room_return_other_file
import incadent.shared.generated.resources.room_return_text
import incadent.shared.generated.resources.room_return_title
import incadent.shared.generated.resources.room_return_waiting
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** the "Ваша карточка в комнате" sheet over the room a member came back to */
@Composable
fun RoomReturnUi(
    state: RoomReturnState,
    modifier: Modifier = Modifier,
) {
    val pick = rememberFilePicker { state.eventSink(RoomReturnEvent.FilePicked(it)) }
    AppBottomSheet(onDismissRequest = { state.eventSink(RoomReturnEvent.Closed) }) {
        RoomReturnContent(state, pick, modifier)
    }
}

/** the body of the sheet on its own, a screenshot test cannot see the sheet window */
@Composable
fun RoomReturnContent(
    state: RoomReturnState,
    pick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sink = state.eventSink
    val step = state.step
    // a new hero takes the "Ваш персонаж" form the join already has
    if (step is ReturnStep.NewCharacter) {
        CharacterContent(
            RoomSheet.Character(
                state.campaignName,
                emptyList(),
                step.form,
            ),
            modifier = modifier,
            onEvent = {
                when (it) {
                    is RoomEvent.CharacterChanged -> sink(RoomReturnEvent.FormChanged(it.form))
                    RoomEvent.CharacterSaved -> sink(RoomReturnEvent.NewSaved)
                    RoomEvent.CharacterLater, RoomEvent.Dismissed -> sink(RoomReturnEvent.Closed)
                    else -> Unit
                }
            },
        )
        return
    }
    AppSheetColumn(modifier, spacing = 12.dp, scroll = true, header = {
        AppSheetHeader(
            title = stringResource(Res.string.room_return_title),
            overline = state.campaignName,
            onClose = { sink(RoomReturnEvent.Closed) },
        )
    }) {
        // the old record comes with the first sync of the room, until then its line says so
        val waitingLine = stringResource(Res.string.room_return_waiting)
        val card = if (state.waiting) state.card.copy(character = waitingLine) else state.card
        MemberInfo(card, Modifier.fillMaxWidth().appCard(AppShapes.Field).padding(10.dp))
        when (step) {
            ReturnStep.Start ->
                Choices(
                    Res.string.room_return_text,
                    Choice(Res.string.room_return_load, Res.string.room_return_load_hint, onClick = pick),
                    Choice(Res.string.room_return_no_file, Res.string.room_return_no_file_hint) {
                        sink(RoomReturnEvent.NoFileClicked)
                    },
                )
            ReturnStep.NoFile ->
                Choices(
                    Res.string.room_return_no_file_text,
                    Choice(
                        Res.string.room_return_bare,
                        Res.string.room_return_bare_hint,
                        enabled = !state.waiting,
                    ) { sink(RoomReturnEvent.BareClicked) },
                    Choice(
                        Res.string.room_return_new,
                        Res.string.room_return_new_hint,
                    ) { sink(RoomReturnEvent.NewClicked) },
                )
            is ReturnStep.Picked -> PickedFile(step, state, pick)
        }
    }
}

@Composable
private fun ColumnScope.PickedFile(
    step: ReturnStep.Picked,
    state: RoomReturnState,
    pick: () -> Unit,
) {
    val hero = step.hero
    Row(
        modifier = Modifier.fillMaxWidth().appCard(AppShapes.Field).padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppTitleSubtitle(
            title = step.fileName,
            subtitle =
                when {
                    hero != null -> characterLine(hero.name, hero.race, hero.characterClass, hero.level)
                    state.failed -> stringResource(Res.string.room_return_file_wrong)
                    else -> ""
                },
            modifier = Modifier.weight(1f),
            titleColor = AppPalette.TextHeading,
            maxLines = 2,
        )
        Text(
            text = stringResource(Res.string.room_return_other_file),
            modifier =
                Modifier
                    .clip(AppShapes.Control)
                    .clickable(onClick = pick)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            color = AppPalette.Gold,
            style = MaterialTheme.typography.labelLarge,
        )
    }
    FormPrimaryButton(
        text = stringResource(Res.string.room_return_attach),
        onClick = { state.eventSink(RoomReturnEvent.AttachClicked) },
        enabled = state.canAttach,
    )
}

private class Choice(
    val title: StringResource,
    val hint: StringResource,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

// a step of two answers, the first one in gold
@Composable
private fun Choices(
    text: StringResource,
    main: Choice,
    other: Choice,
) {
    Text(text = stringResource(text), style = MaterialTheme.typography.bodyMedium, color = AppPalette.TextDescription)
    RoomChoiceRow(stringResource(main.title), stringResource(main.hint), main.onClick, enabled = main.enabled)
    RoomChoiceRow(stringResource(other.title), stringResource(other.hint), other.onClick, main = false)
}
