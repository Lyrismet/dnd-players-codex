package com.lyrismet.incadent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.feature.session.presentation.detail.SessionDetailEvent
import com.lyrismet.incadent.feature.session.presentation.detail.SessionDetailState
import com.lyrismet.incadent.feature.session.presentation.detail.SessionDetailUi
import com.lyrismet.incadent.feature.session.presentation.detail.SessionEntryItem
import com.lyrismet.incadent.feature.session.presentation.detail.SessionEntrySegment
import com.lyrismet.incadent.feature.session.presentation.detail.SessionFeedItem
import com.lyrismet.incadent.feature.session.presentation.detail.SessionFeedState
import com.lyrismet.incadent.feature.session.presentation.detail.SessionHeaderState
import kotlinx.browser.window

// enough notes to scroll on any screen
private const val SAMPLE_NOTES = 40L

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // "?plain" shows a bare field instead, it tells a Compose bug from a bug of the app's own input
    val plain = window.location.search == "?plain"
    ComposeViewport { AppTheme { if (plain) PlainField() else SpikeSession() } }
}

@Composable
private fun PlainField() {
    var value by remember { mutableStateOf(TextFieldValue()) }
    BasicTextField(value, { value = it }, Modifier.fillMaxSize().background(Color.White).padding(48.dp))
}

/** the real session feed on made up notes, typing and sending work and everything else is ignored */
@Composable
private fun SpikeSession() {
    var state by remember { mutableStateOf(sampleState()) }
    SessionDetailUi(state.copy(eventSink = { state = state.after(it) }))
}

private fun SessionDetailState.after(event: SessionDetailEvent): SessionDetailState =
    when (event) {
        is SessionDetailEvent.DraftChanged ->
            copy(draft = event.text, draftSelection = event.selection, draftComposition = event.composition)
        SessionDetailEvent.SubmitEntryClicked ->
            copy(
                feed = feed.copy(items = feed.items + note(feed.items.size + 1L, draft)),
                draft = "",
                draftSelection = TextRange.Zero,
                draftComposition = null,
            )
        else -> this
    }

private fun sampleState() =
    SessionDetailState(
        isLoading = false,
        header = SessionHeaderState(overline = "I", title = "Мыс Скарра", dateLabel = "4 декабря"),
        feed = SessionFeedState(items = (1..SAMPLE_NOTES).map { note(it, "Заметка $it. Руны светятся в прилив") }),
    )

private fun note(
    id: Long,
    text: String,
) = SessionFeedItem.Note(SessionEntryItem(id, "20:05", edited = false, listOf(SessionEntrySegment.Text(text))))
