package com.lyrismet.incadent.core.tutorial

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TutorialControllerTest {
    private val settings = MapSettings()
    private val controller = TutorialController(settings)

    @Test
    fun `next walks the chain in order and passes it after the last hint`() {
        controller.start(TutorialStep.LIVE_SESSION)
        controller.next()
        assertEquals(TutorialStep.MENTION, controller.step.value)
        controller.next()
        controller.next()
        assertNull(controller.step.value)
        assertFalse(TutorialChain.SESSION in controller.pending.value)

        controller.start(TutorialStep.LIVE_SESSION)
        assertNull(controller.step.value)
    }

    @Test
    fun `skip ends the whole way`() {
        controller.start(TutorialStep.MENTION)
        controller.skip()

        assertNull(controller.step.value)
        assertEquals(emptyList(), controller.pending.value)
        assertEquals(emptyList(), TutorialController(settings).pending.value)
    }

    @Test
    fun `a passed chain stays passed after a restart and a paused one does not`() {
        controller.start(TutorialStep.CODEX_SWIPE)
        controller.next()
        controller.start(TutorialStep.SKILL)
        controller.pause()

        assertNull(controller.step.value)
        assertEquals(TutorialChain.entries - TutorialChain.CODEX, TutorialController(settings).pending.value)
    }

    @Test
    fun `replay brings every chain back and asks for the sessions once`() {
        controller.start(TutorialStep.LIVE_SESSION)
        controller.skip()
        controller.replay()

        assertEquals(TutorialChain.entries.toList(), TutorialController(settings).pending.value)
        assertTrue(controller.replayRequested.value)
        controller.start(TutorialStep.LIVE_SESSION)
        assertEquals(TutorialStep.LIVE_SESSION, controller.step.value)
        controller.onReplayHandled()
        assertFalse(controller.replayRequested.value)
    }

    @Test
    fun `a hint on screen is not replaced by another chain`() {
        controller.start(TutorialStep.LIVE_SESSION)
        controller.start(TutorialStep.SKILL)

        assertEquals(TutorialStep.LIVE_SESSION, controller.step.value)
    }

    @Test
    fun `the chains hold every step once and in the order of the way`() {
        assertEquals(TutorialStep.entries.toList(), TutorialChain.entries.flatMap { it.steps })
    }
}
