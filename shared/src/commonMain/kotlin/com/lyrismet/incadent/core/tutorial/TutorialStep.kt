package com.lyrismet.incadent.core.tutorial

import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.tutorial_codex_swipe
import incadent.shared.generated.resources.tutorial_live_session
import incadent.shared.generated.resources.tutorial_mention
import incadent.shared.generated.resources.tutorial_mention_trigger
import incadent.shared.generated.resources.tutorial_open_codex
import incadent.shared.generated.resources.tutorial_open_me
import incadent.shared.generated.resources.tutorial_open_sessions
import incadent.shared.generated.resources.tutorial_session_swipe
import incadent.shared.generated.resources.tutorial_skill
import org.jetbrains.compose.resources.StringResource

/**
 * one hint, the entries stand in the order of the way through the app. [above] is where its card would rather stand,
 * [swipe] opens the row to its delete action, and [opens] leads to the next hint: its target is tapped for real
 */
enum class TutorialStep(
    val text: StringResource,
    val above: Boolean = false,
    val swipe: Boolean = false,
    val opens: Boolean = false,
) {
    LIVE_SESSION(Res.string.tutorial_live_session, opens = true),
    MENTION(Res.string.tutorial_mention),
    MENTION_TRIGGER(Res.string.tutorial_mention_trigger, above = true),
    OPEN_SESSIONS(Res.string.tutorial_open_sessions, above = true, opens = true),
    SESSION_SWIPE(Res.string.tutorial_session_swipe, above = true, swipe = true),
    OPEN_CODEX(Res.string.tutorial_open_codex, above = true, opens = true),
    CODEX_SWIPE(Res.string.tutorial_codex_swipe, swipe = true),
    OPEN_ME(Res.string.tutorial_open_me, above = true, opens = true),
    SKILL(Res.string.tutorial_skill),
    ;

    val chain: TutorialChain get() = TutorialChain.entries.first { this in it.steps }

    /** the next hint of the same chain, null after its last one */
    val following: TutorialStep? get() = chain.steps.getOrNull(chain.steps.indexOf(this) + 1)
}

/** a part of the way: how to get to a screen and its hints, shown once, [tag] is how that is stored */
enum class TutorialChain(
    val tag: String,
    vararg steps: TutorialStep,
) {
    SESSION("session", TutorialStep.LIVE_SESSION, TutorialStep.MENTION, TutorialStep.MENTION_TRIGGER),
    SESSIONS("sessions", TutorialStep.OPEN_SESSIONS, TutorialStep.SESSION_SWIPE),
    CODEX("codex", TutorialStep.OPEN_CODEX, TutorialStep.CODEX_SWIPE),
    ME("me", TutorialStep.OPEN_ME, TutorialStep.SKILL),
    ;

    val steps: List<TutorialStep> = steps.toList()
}
