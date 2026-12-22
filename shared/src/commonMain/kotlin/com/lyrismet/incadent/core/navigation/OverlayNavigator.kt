package com.lyrismet.incadent.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import com.slack.circuit.runtime.GoToNavigator
import com.slack.circuit.runtime.screen.Screen

/** the stack of screens drawn over the whole app, empty while nothing is open, the last one is on top */
class OverlayNavigator : GoToNavigator {
    private val stack = mutableStateListOf<Screen>()

    val top: Screen? get() = stack.lastOrNull()

    override fun goTo(screen: Screen): Boolean = stack.add(screen)

    fun pop() {
        stack.removeLastOrNull()
    }

    fun keepOnly(stays: (Screen) -> Boolean) {
        stack.retainAll(stays)
    }
}

/** one stack for the whole app, a switch to another [campaignId] closes every screen on it that does not [stays] */
@Composable
fun rememberOverlayNavigator(
    campaignId: String?,
    stays: (Screen) -> Boolean,
): OverlayNavigator {
    val overlay = remember { OverlayNavigator() }
    remember(campaignId) { overlay.keepOnly(stays) }
    return overlay
}

/** where a presenter opens a screen over the app, the app root provides it */
val LocalOverlayNavigator =
    compositionLocalOf<GoToNavigator> { error("no overlay navigator provided") }
