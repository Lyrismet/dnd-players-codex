package com.lyrismet.incadent.core.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.appTabBarItems
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.BottomTabBar
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import com.lyrismet.incadent.feature.codex.domain.model.CharacterSheet
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.codex.presentation.CodexState
import com.lyrismet.incadent.feature.codex.presentation.CodexTab
import com.lyrismet.incadent.feature.codex.presentation.CodexUi
import com.lyrismet.incadent.feature.codex.presentation.PartyCodexItem
import com.lyrismet.incadent.feature.codex.presentation.style.toStatusColor
import com.lyrismet.incadent.feature.codex.presentation.summary.EntityRef
import com.lyrismet.incadent.feature.me.domain.abilityStrips
import com.lyrismet.incadent.feature.me.presentation.StripCard
import com.lyrismet.incadent.feature.mention.domain.MentionEntity
import com.lyrismet.incadent.feature.mention.presentation.toChipItem
import com.lyrismet.incadent.feature.session.presentation.detail.SessionDetailState
import com.lyrismet.incadent.feature.session.presentation.detail.SessionDetailUi
import com.lyrismet.incadent.feature.session.presentation.detail.SessionEntryItem
import com.lyrismet.incadent.feature.session.presentation.detail.SessionEntrySegment
import com.lyrismet.incadent.feature.session.presentation.detail.SessionFeedItem
import com.lyrismet.incadent.feature.session.presentation.detail.SessionFeedState
import com.lyrismet.incadent.feature.session.presentation.list.LiveSessionItem
import com.lyrismet.incadent.feature.session.presentation.list.SessionListItem
import com.lyrismet.incadent.feature.session.presentation.list.SessionListState
import com.lyrismet.incadent.feature.session.presentation.list.SessionListUi
import com.russhwolf.settings.MapSettings
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private val Ylva = MentionEntity.NpcMention(2, "Сестра Ильва", NpcStatus.FRIEND, NpcLifeState.ALIVE).toChipItem()

private val Sessions =
    SessionListState(
        campaignName = "Пример · Тени над бродом",
        campaignId = "example",
        exampleOpen = true,
        liveSession =
            LiveSessionItem(
                3,
                "III",
                "Сессия 3",
                "Руины под мельницей",
                "12 декабря 2026",
                "Заметок: 4 · последняя в 09:46",
                listOf(Ylva),
            ),
        sessions =
            listOf(
                SessionListItem(2, "II", 2, "Трактир «Старый брод»", "5 декабря 2026", 5, 7),
                SessionListItem(1, "I", 1, "Ворота Бродмура", "28 ноября 2026", 6, 5),
            ),
        isLoading = false,
    )

// the card of a hint by its target in the lit part of a dark screen, and the row of the example over the sessions
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class TutorialScreenshotTest {
    private fun capture(
        name: String,
        step: TutorialStep?,
        content: @Composable () -> Unit,
    ) {
        val controller = TutorialController(MapSettings())
        if (step == null) controller.passAll() else controller.start(step)
        captureRoboImage("tutorial/$name.png") {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                AppTheme { TutorialHost(controller, enabled = true, content = content) }
            }
        }
    }

    private fun TutorialController.passAll() {
        start(TutorialStep.LIVE_SESSION)
        skip()
    }

    @Test
    fun `the live session is lit with its hint under it`() =
        capture("live_session", TutorialStep.LIVE_SESSION) { SessionListUi(Sessions) }

    @Test
    fun `the last row stands open with its hint over it`() =
        capture("session_swipe", TutorialStep.SESSION_SWIPE) { SessionListUi(Sessions) }

    @Test
    fun `the row of the example stays once the hints are gone`() =
        capture("example_row", null) { SessionListUi(Sessions) }

    @Test
    fun `a mention is outlined in its note`() = capture("mention", TutorialStep.MENTION) { LiveSession() }

    @Test
    fun `the at button is outlined in the note field`() =
        capture("mention_trigger", TutorialStep.MENTION_TRIGGER) { LiveSession() }

    @Test
    fun `the first record of the codex stands open`() =
        capture("codex_swipe", TutorialStep.CODEX_SWIPE) {
            val color = NpcStatus.FRIEND.toStatusColor()
            val aria = PartyCodexItem(1, "Ария", "А", null, color, "В составе", color, "Ваш персонаж", "")
            CodexUi(
                CodexState(
                    activeTab = CodexTab.ALL,
                    party = listOf(aria),
                    firstRef = EntityRef.Party(1),
                    isLoading = false,
                ),
            )
        }

    @Test
    fun `the first skill of the sheet is lit`() =
        capture("skill", TutorialStep.SKILL) {
            Box(Modifier.padding(top = 80.dp)) {
                StripCard(abilityStrips(CharacterSheet(), level = 1).first(), onEvent = {}) { _, _ -> 0 }
            }
        }

    @Test
    fun `the tab the way goes on to is lit with its hint over it`() =
        capture("open_codex", TutorialStep.OPEN_CODEX) { TabBar(TutorialStep.OPEN_CODEX, index = 1) }

    @Test
    fun `the raised tab is lit whole`() =
        capture("open_me", TutorialStep.OPEN_ME) { TabBar(TutorialStep.OPEN_ME, index = 2, outset = 8.dp) }

    @Composable
    private fun TabBar(
        step: TutorialStep,
        index: Int,
        outset: Dp = 0.dp,
    ) = Column {
        Box(Modifier.weight(1f)) { SessionListUi(Sessions) }
        BottomTabBar(
            tabs = appTabBarItems(combatRound = null),
            selectedIndex = 0,
            onTabSelect = {},
            tabModifier = { Modifier.tutorialTarget(step.takeIf { _ -> it == index }, outset) },
        )
    }

    @Composable
    private fun LiveSession() {
        val note =
            SessionEntryItem(
                1,
                "09:46",
                false,
                listOf(
                    SessionEntrySegment.Text("Нашли!"),
                    SessionEntrySegment.Mention(Ylva),
                    SessionEntrySegment.Text("жива, только просит не шуметь."),
                ),
            )
        val state =
            SessionDetailState(isLoading = false, feed = SessionFeedState(items = listOf(SessionFeedItem.Note(note))))
        SessionDetailUi(state.copy(header = state.header.copy(isLive = true)))
    }
}
