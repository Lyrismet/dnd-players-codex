package com.lyrismet.incadent

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.navigation.AppTab
import com.lyrismet.incadent.core.tutorial.TutorialController
import com.lyrismet.incadent.core.tutorial.TutorialStep
import com.lyrismet.incadent.core.tutorial.tutorialTarget

// a tab that already shows its root screen has nothing to open
@Composable
internal fun Modifier.tutorialTab(
    tabs: AppTabsState,
    tab: AppTab,
): Modifier {
    val step =
        when (tab) {
            AppTab.SESSIONS -> TutorialStep.OPEN_SESSIONS
            AppTab.CODEX -> TutorialStep.OPEN_CODEX
            AppTab.ME -> TutorialStep.OPEN_ME
            AppTab.COMBAT, AppTab.SETTINGS -> null
        }
    val isOpen = tabs.selectedTab == tab && tabs.stackOf(tab).backStack.size == 1
    // the raised button stands out of the bar
    return tutorialTarget(step.takeUnless { isOpen }, outset = if (tab == AppTab.ME) 8.dp else 0.dp)
}

// the hints start over from the sessions - jump there and pop its stack to root, like onTabTapped does
@Composable
internal fun HandleTutorialReplay(
    controller: TutorialController,
    tabs: AppTabsState,
) {
    val replayRequested by controller.replayRequested.collectAsState()
    LaunchedEffect(replayRequested) {
        if (replayRequested) {
            tabs.selectedTabIndex.value = AppTab.SESSIONS.ordinal
            popToRoot(tabs.sessions)
            controller.onReplayHandled()
        }
    }
}
