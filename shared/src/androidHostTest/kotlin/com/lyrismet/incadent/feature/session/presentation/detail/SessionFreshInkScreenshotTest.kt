package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.runtime.CompositionLocalProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private fun note(
    id: Long,
    time: String,
    text: String,
    edited: Boolean = false,
) = SessionFeedItem.Note(SessionEntryItem(id, time, edited, listOf(SessionEntrySegment.Text(text))))

// the note just edited or jumped to is written in gold with a line beside it, no plate, less motion holds the frame
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class SessionFreshInkScreenshotTest {
    private val notes =
        listOf(
            note(1, "20:05", "Высадились в бухте у мыса"),
            note(
                2,
                "20:12",
                "Скарр просит треть груза за проход мимо рифов и одного из нас в заложники",
                edited = true,
            ),
            note(3, "20:31", "Нашли на камнях руны, это знак культа Кракена"),
        )

    private fun capture(
        name: String,
        feed: SessionFeedState,
    ) {
        captureRoboImage("session/$name.png") {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                AppTheme { SessionDetailUi(SessionDetailState(isLoading = false, feed = feed)) }
            }
        }
    }

    @Test
    fun `an edited note shows fresh ink`() {
        capture("ink_edited", SessionFeedState(items = notes, writtenEntryId = 2))
    }

    @Test
    fun `a note opened from related notes shows fresh ink`() {
        capture("ink_jump", SessionFeedState(items = notes, highlightedEntryId = 3, focusIndex = 2))
    }

    @Test
    fun `a feed at rest has no gold`() {
        capture("ink_none", SessionFeedState(items = notes))
    }
}
