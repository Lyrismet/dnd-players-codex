package com.lyrismet.incadent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventState
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.BottomTabBar
import com.lyrismet.incadent.core.designsystem.component.ConfirmationDialog
import com.lyrismet.incadent.core.designsystem.component.FloatingBarLift
import com.lyrismet.incadent.core.designsystem.component.LocalFloatingBarLift
import com.lyrismet.incadent.core.designsystem.component.UndoToast
import com.lyrismet.incadent.core.designsystem.component.dismissKeyboardOnTap
import com.lyrismet.incadent.core.designsystem.component.floatingBarAnchor
import com.lyrismet.incadent.core.navigation.AppTab
import com.lyrismet.incadent.core.navigation.BackAction
import com.lyrismet.incadent.core.navigation.LocalTabSelected
import com.lyrismet.incadent.core.navigation.resolveBackAction
import com.lyrismet.incadent.core.swipehint.SwipeHintReplayController
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.codex.presentation.CodexScreen
import com.lyrismet.incadent.feature.combat.presentation.list.CombatListScreen
import com.lyrismet.incadent.feature.me.presentation.MeScreen
import com.lyrismet.incadent.feature.session.presentation.list.SessionListScreen
import com.lyrismet.incadent.feature.settings.presentation.SettingsScreen
import com.slack.circuit.backstack.SaveableBackStack
import com.slack.circuit.backstack.rememberSaveableBackStack
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.screen.Screen
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.action_cancel
import incadent.shared.generated.resources.app_exit_confirm
import incadent.shared.generated.resources.app_exit_text
import incadent.shared.generated.resources.app_exit_title
import org.jetbrains.compose.resources.stringResource

/** a tab's back stack, plus a navigator used only for tab-level actions (not for back presses) */
internal class TabStack(
    val backStack: SaveableBackStack,
    val navigator: Navigator,
)

/** selected tab and each tab's stack, hoisted above AppEnvironment so a locale change keeps them */
internal class AppTabsState(
    val selectedTabIndex: MutableState<Int>,
    val sessions: TabStack,
    val codex: TabStack,
    val me: TabStack,
    val combat: TabStack,
    val settings: TabStack,
) {
    val selectedTab: AppTab get() = AppTab.entries[selectedTabIndex.value]

    fun stackOf(tab: AppTab): TabStack =
        when (tab) {
            AppTab.SESSIONS -> sessions
            AppTab.CODEX -> codex
            AppTab.ME -> me
            AppTab.SETTINGS -> settings
            AppTab.COMBAT -> combat
        }
}

@Composable
internal fun rememberAppTabsState(): AppTabsState {
    val selectedTabIndex = rememberSaveable { mutableStateOf(AppTab.SESSIONS.ordinal) }
    val sessions = rememberTabStack(SessionListScreen)
    val codex = rememberTabStack(CodexScreen)
    val me = rememberTabStack(MeScreen)
    val combat = rememberTabStack(CombatListScreen)
    val settings = rememberTabStack(SettingsScreen)
    return remember(selectedTabIndex, sessions, codex, me, combat, settings) {
        AppTabsState(selectedTabIndex, sessions, codex, me, combat, settings)
    }
}

@Composable
private fun rememberTabStack(root: Screen): TabStack {
    val backStack = rememberSaveableBackStack(root = root)
    // no back handler here: back presses are handled inside each tab, and only for the selected one
    val navigator = rememberCircuitNavigator(backStack, onRootPop = {}, enableBackHandler = false)
    return remember(backStack, navigator) { TabStack(backStack, navigator) }
}

@Composable
internal fun AppTabHost(
    undoController: UndoController,
    swipeHintReplayController: SwipeHintReplayController,
    tabs: AppTabsState,
    onExit: () -> Unit,
    combatRound: Int?,
) {
    val pendingUndo by undoController.current.collectAsState()
    val selectedTab = tabs.selectedTab
    HandleSwipeHintReplay(swipeHintReplayController, tabs)
    var isExitConfirmVisible by remember { mutableStateOf(false) }
    // the tab bar stays put under the keyboard, so the content only lifts by the keyboard height beyond it
    val ime = WindowInsets.ime
    // plain set, a new entry always arrives with the selected tab changing, which recomposes this anyway
    val composedTabs = remember { mutableSetOf<AppTab>() }
    composedTabs += selectedTab
    var tabBarHeightPx by remember { mutableIntStateOf(0) }
    ClearFocusOnTabChange(selectedTab)
    val lifts = remember { AppTab.entries.associateWith { FloatingBarLift() } }
    val undoLift = with(LocalDensity.current) { lifts.getValue(selectedTab).height.toDp() }

    // reached only when the selected tab's own back handler passes, i.e. at a tab root
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = { handleTabRootBack(tabs) { isExitConfirmVisible = true } },
    )

    // the gap above the tab bar and its notch show this, iOS has no dark window behind compose
    Column(modifier = Modifier.fillMaxSize().background(AppPalette.Background).dismissKeyboardOnTap()) {
        // tabs stay composed and zero-sized when hidden so their nav stack and ui state survive switching away
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .liftAboveKeyboard(ime) { tabBarHeightPx },
        ) {
            AppTab.entries.forEach { tab ->
                // a tab composes the first time it is shown and then stays, so its nav stack and ui state survive
                if (tab in composedTabs) {
                    CompositionLocalProvider(LocalFloatingBarLift provides lifts.getValue(tab)) {
                        Box(modifier = tabContentModifier(selectedTab == tab)) {
                            TabBackstackHost(tabs.stackOf(tab), isSelected = selectedTab == tab)
                        }
                    }
                }
            }
            UndoToast(
                action = pendingUndo,
                onUndo = undoController::undo,
                onFollowUp = undoController::followUp,
                onDismiss = undoController::dismiss,
                modifier = floatingBarAnchor(bottomInset = 12.dp + undoLift),
            )
        }
        BottomTabBar(
            modifier = Modifier.onSizeChanged { tabBarHeightPx = it.height },
            tabs = appTabBarItems(combatRound),
            selectedIndex = tabs.selectedTabIndex.value,
            onTabSelect = { index -> onTabTapped(tabs, index) },
        )
    }

    if (isExitConfirmVisible) {
        ConfirmationDialog(
            title = stringResource(Res.string.app_exit_title),
            text = stringResource(Res.string.app_exit_text),
            onConfirm = onExit,
            onDismiss = { isExitConfirmVisible = false },
            confirmLabel = stringResource(Res.string.app_exit_confirm),
            dismissLabel = stringResource(Res.string.action_cancel),
        )
    }
}

// a field left focused in a hidden tab would bring the keyboard back over another tab when the app returns
@Composable
private fun ClearFocusOnTabChange(selectedTab: AppTab) {
    val focusManager = LocalFocusManager.current
    LaunchedEffect(selectedTab) { focusManager.clearFocus(force = true) }
}

// settings asked to replay the sessions swipe hint - jump there and pop its stack to root, like onTabTapped does
@Composable
private fun HandleSwipeHintReplay(
    controller: SwipeHintReplayController,
    tabs: AppTabsState,
) {
    val sessionsReplayRequested by controller.sessionsReplayRequested.collectAsState()
    LaunchedEffect(sessionsReplayRequested) {
        if (sessionsReplayRequested) {
            tabs.selectedTabIndex.value = AppTab.SESSIONS.ordinal
            popToRoot(tabs.sessions)
            controller.onSessionsReplayHandled()
        }
    }
}

private fun handleTabRootBack(
    tabs: AppTabsState,
    onExitRequested: () -> Unit,
) {
    val tab = tabs.selectedTab
    val stack = tabs.stackOf(tab)
    val depth = stack.backStack.size
    when (resolveBackAction(isOnSessionsTab = tab == AppTab.SESSIONS, activeTabDepth = depth)) {
        BackAction.Pop -> stack.navigator.pop()
        BackAction.SwitchToSessions -> tabs.selectedTabIndex.value = AppTab.SESSIONS.ordinal
        BackAction.ConfirmExit -> onExitRequested()
    }
}

// tapping the active tab returns it to its root, tapping another tab just switches to it
private fun onTabTapped(
    tabs: AppTabsState,
    index: Int,
) {
    if (index != tabs.selectedTabIndex.value) {
        tabs.selectedTabIndex.value = index
        return
    }
    val stack = tabs.stackOf(AppTab.entries[index])
    popToRoot(stack)
}

private fun popToRoot(stack: TabStack) {
    repeat(stack.backStack.size - 1) { stack.navigator.pop() }
}

// read while measuring, so the keyboard sliding in does not recompose the whole host each frame
private fun Modifier.liftAboveKeyboard(
    ime: WindowInsets,
    reservedBottomPx: () -> Int,
): Modifier =
    layout { measurable, constraints ->
        val lift = (ime.getBottom(this) - reservedBottomPx()).coerceAtLeast(0)
        val height = (constraints.maxHeight - lift).coerceAtLeast(0)
        val placeable =
            measurable.measure(
                constraints.copy(minHeight = minOf(constraints.minHeight, height), maxHeight = height),
            )
        layout(placeable.width, (placeable.height + lift).coerceIn(constraints.minHeight, constraints.maxHeight)) {
            placeable.place(0, 0)
        }
    }

private fun tabContentModifier(visible: Boolean): Modifier =
    if (visible) Modifier.fillMaxSize() else Modifier.size(0.dp)

// each tab gets its own dispatcher, enabled only while selected, so hidden tabs never swallow a back press
@Composable
private fun TabBackstackHost(
    stack: TabStack,
    isSelected: Boolean,
) {
    val owner = rememberNavigationEventDispatcherOwner(enabled = isSelected)
    CompositionLocalProvider(
        LocalNavigationEventDispatcherOwner provides owner,
        LocalTabSelected provides isSelected,
    ) {
        val navigator = rememberCircuitNavigator(stack.backStack, onRootPop = {})
        NavigableCircuitContent(navigator = navigator, backStack = stack.backStack)
    }
}
