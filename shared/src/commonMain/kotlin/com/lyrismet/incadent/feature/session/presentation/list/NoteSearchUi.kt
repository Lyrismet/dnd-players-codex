package com.lyrismet.incadent.feature.session.presentation.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.EmptyState
import com.lyrismet.incadent.core.designsystem.component.EmptyStateAction
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.scrollEdgeFade
import com.lyrismet.incadent.core.format.joinWithDot
import com.lyrismet.incadent.feature.mention.presentation.MentionText
import com.lyrismet.incadent.feature.session.domain.NoteQuery
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.session_search_day_format
import incadent.shared.generated.resources.session_search_empty_reset
import incadent.shared.generated.resources.session_search_empty_text
import incadent.shared.generated.resources.session_search_empty_title
import incadent.shared.generated.resources.session_search_found
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** the found notes in place of the session cards, or the way out of a search that found none */
@Composable
internal fun NoteSearchResultsList(
    results: NoteSearchResults,
    eventSink: (SessionListEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (results.days.isEmpty()) {
        EmptyState(
            title = stringResource(Res.string.session_search_empty_title),
            text = stringResource(Res.string.session_search_empty_text, results.query),
            modifier = modifier,
            primaryAction =
                EmptyStateAction(stringResource(Res.string.session_search_empty_reset)) {
                    eventSink(SessionListEvent.SearchQueryChanged(""))
                },
        )
        return
    }
    // another query starts from its first note
    key(results.query) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize().scrollEdgeFade(listState),
            contentPadding = PaddingValues(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "count") {
                Text(
                    pluralStringResource(Res.plurals.session_search_found, results.noteCount, results.noteCount),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.SmallPlus),
                    color = AppPalette.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            // shortcut: a day is one lazy item, split it by note once a day holds hundreds of them
            items(results.days, key = { "${it.sessionId}-${it.day}" }) { day ->
                FoundDayCard(day, results.words) { entryId ->
                    eventSink(SessionListEvent.FoundNoteClicked(day.sessionId, entryId))
                }
            }
        }
    }
}

@Composable
private fun FoundDayCard(
    day: FoundDayItem,
    words: NoteQuery,
    onNoteClick: (entryId: Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().appCard(background = AppPalette.SurfaceVariant)) {
        SectionOverline(
            text = joinWithDot(day.numberLabel, day.title),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            style = OverlineStyle.Field,
            fontSize = AppFontSize.Caption,
            // apart from the title, so a long one is cut and the day stays
            inlineContent = {
                Text(
                    " · " + stringResource(Res.string.session_search_day_format, day.day),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = AppFontSize.Caption,
                            letterSpacing = OverlineStyle.Field.letterSpacing,
                        ),
                    color = AppPalette.Gold,
                    maxLines = 1,
                )
            },
        )
        day.notes.forEach { note ->
            AppDivider()
            FoundNoteRow(note, words, onClick = { onNoteClick(note.entryId) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoundNoteRow(
    note: FoundNoteItem,
    words: NoteQuery,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            note.timeLabel,
            style =
                MaterialTheme.typography.bodySmall.copy(
                    fontSize = AppFontSize.SmallPlus,
                    fontFeatureSettings = "tnum",
                ),
            color = AppPalette.TextSecondary,
            modifier = Modifier.width(38.dp).padding(top = 2.dp),
        )
        MentionText(
            segments = note.segments,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = AppFontSize.MediumPlus, lineHeight = 21.sp),
            color = AppPalette.TextPrimary,
            onEntityClick = null,
            modifier = Modifier.weight(1f),
            highlight = words::matchesIn,
        )
    }
}
