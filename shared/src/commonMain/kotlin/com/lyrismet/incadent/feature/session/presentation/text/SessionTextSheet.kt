package com.lyrismet.incadent.feature.session.presentation.text

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppToggleCard
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.file.rememberTextSharing
import com.lyrismet.incadent.core.share.PictureShare
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.session_text_actors_hint
import incadent.shared.generated.resources.session_text_actors_toggle
import incadent.shared.generated.resources.session_text_intro_hint
import incadent.shared.generated.resources.session_text_intro_hint_named
import incadent.shared.generated.resources.session_text_intro_next
import incadent.shared.generated.resources.session_text_intro_toggle
import incadent.shared.generated.resources.session_text_preview
import incadent.shared.generated.resources.session_text_send
import incadent.shared.generated.resources.session_text_title
import incadent.shared.generated.resources.share_image_tab_image
import incadent.shared.generated.resources.share_image_tab_text
import org.jetbrains.compose.resources.stringResource

private val PREVIEW_MAX_HEIGHT = 240.dp

/** what the sheet that sends a session draws, [shareNow] is the text waiting to be handed to the system share sheet */
@Immutable
data class SessionTextSheetState(
    val overline: String,
    val withIntro: Boolean,
    val withActors: Boolean,
    // the intro joke names the character marked "я", the hint says so
    val hasCharacter: Boolean,
    val canChangeIntro: Boolean,
    val preview: String,
    val shareNow: String? = null,
    // set while the session is shown as a picture instead of a text
    val picture: SessionPicture? = null,
    val sendingPicture: Boolean = false,
)

/** the two ways a session goes out */
enum class SessionShareMode { TEXT, PICTURE }

sealed interface SessionTextEvent {
    data class ModeChanged(
        val mode: SessionShareMode,
    ) : SessionTextEvent

    data object IntroToggled : SessionTextEvent

    data object ActorsToggled : SessionTextEvent

    /** another intro than the one on show */
    data object IntroChanged : SessionTextEvent

    data object SendClicked : SessionTextEvent

    /** the system share sheet has been shown, or the picture could not be made */
    data object Shared : SessionTextEvent

    data object Dismissed : SessionTextEvent
}

/** the sheet before a session goes out, as a text with two switches or as a picture, with a look at what is sent */
@Composable
fun SessionTextSheet(
    state: SessionTextSheetState,
    onEvent: (SessionTextEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val share = rememberTextSharing()
    // the presenter has put the text together, only the view can open the system share sheet for it
    val currentOnEvent by rememberUpdatedState(onEvent)
    LaunchedEffect(state.shareNow) {
        val text = state.shareNow ?: return@LaunchedEffect
        share(text)
        currentOnEvent(SessionTextEvent.Shared)
    }
    AppBottomSheet(onDismissRequest = { onEvent(SessionTextEvent.Dismissed) }) {
        AppSheetColumn(modifier = modifier, spacing = 12.dp, scroll = true, header = {
            AppSheetHeader(
                overline = state.overline,
                title = stringResource(Res.string.session_text_title),
                onClose = { onEvent(SessionTextEvent.Dismissed) },
            )
        }) {
            AppSegmentedTabs(
                tabs =
                    listOf(
                        SegmentedTab(SessionShareMode.TEXT, stringResource(Res.string.share_image_tab_text)),
                        SegmentedTab(SessionShareMode.PICTURE, stringResource(Res.string.share_image_tab_image)),
                    ),
                selected = if (state.picture == null) SessionShareMode.TEXT else SessionShareMode.PICTURE,
                onSelect = { onEvent(SessionTextEvent.ModeChanged(it)) },
            )
            if (state.picture == null) {
                TextShare(state, onEvent)
            } else {
                PictureShare(
                    sending = state.sendingPicture,
                    onSend = { onEvent(SessionTextEvent.SendClicked) },
                    onDone = { onEvent(SessionTextEvent.Shared) },
                ) { layer, frame -> SessionPictureFrame(state.picture, layer, frame) }
            }
        }
    }
}

// the parts sit straight in the sheet column, its spacing keeps them apart
@Suppress("MultipleEmitters")
@Composable
private fun TextShare(
    state: SessionTextSheetState,
    onEvent: (SessionTextEvent) -> Unit,
) {
    IntroControls(state, onEvent)
    AppToggleCard(
        title = stringResource(Res.string.session_text_actors_toggle),
        hint = stringResource(Res.string.session_text_actors_hint),
        checked = state.withActors,
        onToggle = { onEvent(SessionTextEvent.ActorsToggled) },
    )
    SectionOverline(stringResource(Res.string.session_text_preview), style = OverlineStyle.Page)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(AppShapes.Card, AppPalette.Background, AppPalette.BorderSubtle)
                .heightIn(max = PREVIEW_MAX_HEIGHT)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
    ) {
        Text(
            text = state.preview,
            color = AppPalette.TextPrimary,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.Medium),
        )
    }
    FormPrimaryButton(
        text = stringResource(Res.string.session_text_send),
        onClick = { onEvent(SessionTextEvent.SendClicked) },
    )
}

@Composable
private fun IntroControls(
    state: SessionTextSheetState,
    onEvent: (SessionTextEvent) -> Unit,
) {
    AppToggleCard(
        title = stringResource(Res.string.session_text_intro_toggle),
        hint =
            stringResource(
                if (state.hasCharacter) {
                    Res.string.session_text_intro_hint_named
                } else {
                    Res.string.session_text_intro_hint
                },
            ),
        checked = state.withIntro,
        onToggle = { onEvent(SessionTextEvent.IntroToggled) },
    )
    if (state.canChangeIntro) {
        AppButton(
            text = stringResource(Res.string.session_text_intro_next),
            onClick = { onEvent(SessionTextEvent.IntroChanged) },
            tone = ButtonTone.Neutral,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
