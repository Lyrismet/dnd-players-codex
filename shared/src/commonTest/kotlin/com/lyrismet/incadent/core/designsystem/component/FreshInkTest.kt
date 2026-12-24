package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.test.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private data class Ink(
    val level: Float,
) : CircuitUiState

// the ink level of a row while less motion is asked for
private class StillInkPresenter(
    private val active: MutableStateFlow<Boolean>,
) : Presenter<Ink> {
    @Composable
    override fun present(): Ink {
        val on by active.collectAsState()
        val level = remember { mutableFloatStateOf(0f) }
        CompositionLocalProvider(LocalReduceMotion provides true) { level.floatValue = rememberFreshInk(on) }
        return Ink(level.floatValue)
    }
}

class FreshInkTest {
    @Test
    fun `with less motion the ink is full at once and gone at once`() =
        runTest {
            val active = MutableStateFlow(false)
            StillInkPresenter(active).test {
                active.value = true
                var item = awaitItem()
                while (item.level == 0f) item = awaitItem()
                // no fade in, the first lit frame is already full
                assertEquals(1f, item.level)
                while (item.level == 1f) item = awaitItem()
                // no cooling either, it drops straight to rest
                assertEquals(0f, item.level)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
