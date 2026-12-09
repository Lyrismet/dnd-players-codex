package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.withTimeoutOrNull

// shorter than the 450 ms press-and-hold that opens a quick editor, so releasing that hold never counts as a tap
private const val MAX_TAP_DURATION_MS = 250L

/** clears focus and hides the keyboard on a short tap a descendant hasn't already consumed, a hold is ignored */
fun Modifier.dismissKeyboardOnTap(): Modifier = this then DismissKeyboardOnTapElement

private data object DismissKeyboardOnTapElement : ModifierNodeElement<DismissKeyboardOnTapNode>() {
    override fun create() = DismissKeyboardOnTapNode()

    override fun update(node: DismissKeyboardOnTapNode) = Unit
}

private class DismissKeyboardOnTapNode :
    DelegatingNode(),
    CompositionLocalConsumerModifierNode {
    init {
        delegate(
            SuspendingPointerInputModifierNode {
                awaitEachGesture {
                    awaitFirstDown()
                    val up = withTimeoutOrNull(MAX_TAP_DURATION_MS) { waitForUpOrCancellation() }
                    if (up != null) {
                        currentValueOf(LocalFocusManager).clearFocus()
                        currentValueOf(LocalSoftwareKeyboardController)?.hide()
                    }
                }
            },
        )
    }
}
