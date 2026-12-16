package com.lyrismet.incadent.feature.session.presentation

import androidx.compose.runtime.CompositionLocalProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import com.lyrismet.incadent.feature.session.presentation.detail.EntryAuthorship
import com.lyrismet.incadent.feature.session.presentation.detail.RemoteEditBar
import com.lyrismet.incadent.feature.session.presentation.detail.SessionDetailState
import com.lyrismet.incadent.feature.session.presentation.detail.SessionDetailUi
import com.lyrismet.incadent.feature.session.presentation.detail.SessionEntryItem
import com.lyrismet.incadent.feature.session.presentation.detail.SessionEntrySegment
import com.lyrismet.incadent.feature.session.presentation.detail.SessionFeedItem
import com.lyrismet.incadent.feature.session.presentation.detail.SessionFeedState
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private fun note(
    id: Long,
    time: String,
    text: String,
    authorship: EntryAuthorship = EntryAuthorship(),
    edited: Boolean = false,
) = SessionFeedItem.Note(
    SessionEntryItem(id, time, edited, listOf(SessionEntrySegment.Text(text)), authorship = authorship),
)

// the feed of a shared room - names under the time where the author changes, the mark of another player's edit
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class SessionAuthorshipScreenshotTest {
    private val items =
        listOf(
            note(1, "20:05", "Высадились в бухте у мыса", EntryAuthorship("Аня", 0)),
            note(2, "20:12", "Скарр просит треть груза за проход мимо рифов", EntryAuthorship(null, 0)),
            note(
                3,
                "20:31",
                "Нашли на камнях руны, это знак культа Кракена",
                EntryAuthorship("Дима", 1, editorName = "Лена", canEdit = false, canDelete = false),
                edited = true,
            ),
            note(4, "20:33", "Руны светятся, когда приходит прилив", EntryAuthorship(null, 1, canEdit = false)),
            note(5, "21:02", "Договорились: четверть груза и карта рифов", EntryAuthorship("Кирилл", 2)),
        )

    private fun capture(
        name: String,
        feed: SessionFeedState,
        state: SessionDetailState = SessionDetailState(isLoading = false),
    ) {
        captureRoboImage("session/$name.png") {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                AppTheme { SessionDetailUi(state.copy(feed = feed)) }
            }
        }
    }

    @Test
    fun `the feed of a room names the author where it changes`() {
        capture("room_feed", SessionFeedState(items = items, inRoom = true))
    }

    @Test
    fun `a closed note shows a dashed edit button with a lock`() {
        capture("room_closed_note", SessionFeedState(items = items, inRoom = true, selectedEntryId = 4))
    }

    @Test
    fun `a note of this device keeps the old feed`() {
        val plain = items.map { SessionFeedItem.Note(it.entry.copy(authorship = EntryAuthorship())) }
        capture("local_feed", SessionFeedState(items = plain))
    }

    @Test
    fun `someone else saving the note being edited raises a bar over the composer`() {
        val editing =
            SessionDetailState(
                isLoading = false,
                draft = "Скарр просит треть груза за проход мимо рифов и одного из нас в заложники",
                editingEntryId = 2,
                editingEntryTimeLabel = "20:12",
                remoteEdit = RemoteEditBar("Дима", 1),
            )
        capture("room_remote_edit_bar", SessionFeedState(items = items, inRoom = true, editingEntryId = 2), editing)
    }
}
