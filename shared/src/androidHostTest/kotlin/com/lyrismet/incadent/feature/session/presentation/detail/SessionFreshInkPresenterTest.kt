package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.ui.text.TextRange
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// which note lights up with fresh ink, and that it goes out by itself
@RunWith(RobolectricTestRunner::class)
class SessionFreshInkPresenterTest {
    private val entries =
        FakeSessionEntryRepository(
            listOf(
                SessionEntry(1, NOTE_ID, evening, "Скарр просит треть"),
                SessionEntry(2, NOTE_ID, evening, "Руны светятся"),
            ),
        )

    private fun presenter(
        scope: CoroutineScope,
        focusEntryId: Long? = null,
    ) = sessionDetailPresenter(scope, entries, focusEntryId)

    @Test
    fun `a saved edit lights its note until the ink cools and does not count as a jump`() =
        runTest {
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                awaitUntil { it.feed.items.isNotEmpty() }.eventSink(SessionDetailEvent.EditEntryClicked(1))
                awaitUntil { it.editingEntryId == 1L }
                    .eventSink(SessionDetailEvent.DraftChanged("Скарр врёт", TextRange(10)))
                val typed = awaitUntil { it.draft == "Скарр врёт" }
                assertNull(typed.feed.writtenEntryId)
                typed.eventSink(SessionDetailEvent.SubmitEntryClicked)

                val lit = awaitUntil { it.feed.writtenEntryId != null }
                assertEquals(1L, lit.feed.writtenEntryId)
                assertNull(lit.feed.highlightedEntryId)
                awaitUntil { it.feed.writtenEntryId == null }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a jump from related notes lights the note and the ink cools`() =
        runTest {
            presenter(backgroundScope, focusEntryId = 2).withAndroidLocals().testOnOneThread {
                val lit = awaitUntil { it.feed.focusIndex != null }
                assertEquals(2L, lit.feed.highlightedEntryId)
                awaitUntil { it.feed.highlightedEntryId == null }
                cancelAndIgnoreRemainingEvents()
            }
        }
}
