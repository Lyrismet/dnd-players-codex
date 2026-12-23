package com.lyrismet.incadent.core.review

import com.lyrismet.incadent.core.undo.UNDO_WINDOW_MILLIS
import com.lyrismet.incadent.core.undo.UndoController
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ReviewPromptTest {
    private val prompt = ReviewPrompt()

    private fun TestScope.saveFight(undo: UndoController) = undo.show("Бой сохранён", "", onKept = prompt::ask) {}

    @Test
    fun `the review is asked only after the undo bar has run out`() =
        runTest {
            saveFight(UndoController(backgroundScope))
            advanceTimeBy(UNDO_WINDOW_MILLIS)
            assertEquals(ReviewStage.IDLE, prompt.stage.value)

            runCurrent()
            assertEquals(ReviewStage.REQUESTED, prompt.stage.value)
        }

    @Test
    fun `swiping the bar away asks at once`() =
        runTest {
            val undo = UndoController(backgroundScope)
            saveFight(undo)
            undo.dismiss()
            assertEquals(ReviewStage.REQUESTED, prompt.stage.value)
        }

    @Test
    fun `an undone fight asks for nothing`() =
        runTest {
            val undo = UndoController(backgroundScope)
            saveFight(undo)
            undo.undo()
            advanceTimeBy(UNDO_WINDOW_MILLIS * 2)
            assertEquals(ReviewStage.IDLE, prompt.stage.value)
        }

    @Test
    fun `a second fight of the same launch does not ask again`() =
        runTest {
            val undo = UndoController(backgroundScope)
            saveFight(undo)
            undo.dismiss()
            prompt.onHandled()

            saveFight(undo)
            undo.dismiss()
            assertEquals(ReviewStage.DONE, prompt.stage.value)
        }
}
