package com.lyrismet.incadent.core.tutorial

import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.tutorial_codex_swipe
import incadent.shared.generated.resources.tutorial_live_session
import incadent.shared.generated.resources.tutorial_mention
import incadent.shared.generated.resources.tutorial_mention_trigger
import incadent.shared.generated.resources.tutorial_session_swipe
import incadent.shared.generated.resources.tutorial_skill
import org.jetbrains.compose.resources.StringResource

/** one hint, [above] is where its card would rather stand and [swipe] opens the row to its delete action */
enum class TutorialStep(
    val text: StringResource,
    val above: Boolean = false,
    val swipe: Boolean = false,
) {
    LIVE_SESSION(Res.string.tutorial_live_session),
    SESSION_SWIPE(Res.string.tutorial_session_swipe, above = true, swipe = true),
    MENTION(Res.string.tutorial_mention),
    MENTION_TRIGGER(Res.string.tutorial_mention_trigger, above = true),
    CODEX_SWIPE(Res.string.tutorial_codex_swipe, swipe = true),
    SKILL(Res.string.tutorial_skill),
    ;

    val chain: TutorialChain get() = TutorialChain.entries.first { this in it.steps }
}

/** the hints of one screen in their order, a chain is shown once and [tag] is how that is stored */
enum class TutorialChain(
    val tag: String,
    vararg steps: TutorialStep,
) {
    SESSIONS("sessions", TutorialStep.LIVE_SESSION, TutorialStep.SESSION_SWIPE),
    SESSION("session", TutorialStep.MENTION, TutorialStep.MENTION_TRIGGER),
    CODEX("codex", TutorialStep.CODEX_SWIPE),
    ME("me", TutorialStep.SKILL),
    ;

    val steps: List<TutorialStep> = steps.toList()
}
