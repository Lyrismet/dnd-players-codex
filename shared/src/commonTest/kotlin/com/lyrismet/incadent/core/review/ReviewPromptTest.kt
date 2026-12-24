package com.lyrismet.incadent.core.review

import com.lyrismet.incadent.core.undo.UNDO_WINDOW_MILLIS
import com.lyrismet.incadent.core.undo.UndoController
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ReviewPromptTest {
    private val settings = MapSettings()
    private val prompt = ReviewPrompt(settings)

    private fun TestScope.saveFight(undo: UndoController) = undo.show("Бой сохранён", "", onKept = prompt::ask) {}

    @Test
    fun `the review is asked only after the undo bar has run out`() =
        runTest {
            saveFight(UndoController(backgroundScope))
            advanceTimeBy(UNDO_WINDOW_MILLIS)
            assertFalse(prompt.requested.value)

            runCurrent()
            assertTrue(prompt.requested.value)
        }

    @Test
    fun `swiping the bar away asks at once`() =
        runTest {
            val undo = UndoController(backgroundScope)
            saveFight(undo)
            undo.dismiss()
            assertTrue(prompt.requested.value)
        }

    @Test
    fun `an undone fight asks for nothing`() =
        runTest {
            val undo = UndoController(backgroundScope)
            saveFight(undo)
            undo.undo()
            advanceTimeBy(UNDO_WINDOW_MILLIS * 2)
            assertFalse(prompt.requested.value)
        }

    @Test
    fun `the next review waits for a week even after a restart`() {
        val first = Instant.parse("2026-12-24T20:00:00Z")
        prompt.ask(first)
        prompt.onHandled()

        val restarted = ReviewPrompt(settings)
        restarted.ask(first + 7.days - 1.seconds)
        assertFalse(restarted.requested.value)

        restarted.ask(first + 7.days)
        assertTrue(restarted.requested.value)
    }

    @Test
    fun `a clock set back does not silence the review`() {
        val first = Instant.parse("2026-12-24T20:00:00Z")
        prompt.ask(first)
        prompt.onHandled()

        prompt.ask(first - 30.days)
        assertTrue(prompt.requested.value)
    }
}
