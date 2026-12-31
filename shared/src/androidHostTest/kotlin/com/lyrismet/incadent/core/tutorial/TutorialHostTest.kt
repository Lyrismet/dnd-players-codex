package com.lyrismet.incadent.core.tutorial

import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.tapOrQuickHold
import com.russhwolf.settings.MapSettings
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FRAME_MILLIS = 16L
private const val PATIENCE_MILLIS = 15_000L

// when a hint comes up by itself and when it gives way, on a real composition
// every test on a real activity goes here, a second such class leaves the shared compose dispatcher stuck between classes
@RunWith(RobolectricTestRunner::class)
class TutorialHostTest {
    private val controller = TutorialController(MapSettings())
    private lateinit var activity: ComponentActivity

    private fun show(
        enabled: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent { AppTheme { TutorialHost(controller, enabled, content = content) } }
    }

    // a delay runs on the real clock here, the frames on the looper, so both are let go on together
    private fun waitFor(
        millis: Long = PATIENCE_MILLIS,
        met: () -> Boolean,
    ): Boolean {
        val deadline = System.currentTimeMillis() + millis
        while (!met() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME_MILLIS))
            Thread.sleep(FRAME_MILLIS)
        }
        return met()
    }

    private fun waitForStep(step: TutorialStep) = assertTrue(waitFor { controller.step.value == step }, "$step")

    @Composable
    private fun Target(step: TutorialStep) = Box(Modifier.size(40.dp).tutorialTarget(step))

    @Test
    fun `the hint of the screen comes up by itself once the screen settles`() {
        show { Target(TutorialStep.SKILL) }
        waitForStep(TutorialStep.SKILL)
    }

    @Test
    fun `a hint about the screen that is already open gives way to its next one`() {
        show { Target(TutorialStep.SESSION_SWIPE) }
        waitForStep(TutorialStep.OPEN_SESSIONS)
        waitForStep(TutorialStep.SESSION_SWIPE)
    }

    @Test
    fun `the way goes on once the opened screen is there and from one part to the next`() {
        val open = mutableStateOf(false)
        show {
            if (open.value) Target(TutorialStep.MENTION) else Target(TutorialStep.LIVE_SESSION)
            Target(TutorialStep.OPEN_CODEX)
        }
        waitForStep(TutorialStep.LIVE_SESSION)
        assertFalse(waitFor(millis = 1500) { controller.step.value != TutorialStep.LIVE_SESSION })
        open.value = true
        waitForStep(TutorialStep.MENTION)
        controller.next()
        controller.next()
        waitForStep(TutorialStep.OPEN_CODEX)
    }

    @Test
    fun `only the lit button takes a tap while the hint leads to a screen`() {
        var opened = 0
        var others = 0
        show {
            Column {
                Box(Modifier.size(40.dp).tutorialTarget(TutorialStep.LIVE_SESSION).clickable { opened++ })
                Box(Modifier.size(40.dp).clickable { others++ })
            }
        }
        waitForStep(TutorialStep.LIVE_SESSION)
        waitFor(millis = 200) { false }
        tap(y = 60)
        tap(y = 20)
        assertEquals(1, opened)
        assertEquals(0, others)
    }

    private fun tap(
        y: Int,
        holdMillis: Long = 100,
    ) {
        val view = activity.window.decorView
        val scale = activity.resources.displayMetrics.density
        val now = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach {
            view.dispatchTouchEvent(MotionEvent.obtain(now, now, it, 20 * scale, y * scale, 0))
            waitFor(millis = holdMillis) { false }
        }
    }

    // a note in the feed - the hold selects it and recomposes it, a tap that reaches the parent drops the selection
    @Test
    fun `the release of a hold keeps what the hold selected`() {
        val selected = mutableStateOf(false)
        var outsideTaps = 0
        show(enabled = false) {
            Box(Modifier.size(40.dp).pointerInput(Unit) { detectTapGestures { outsideTaps++ } }) {
                val wasSelected = selected.value
                Box(
                    Modifier.size(40.dp).tapOrQuickHold(
                        onTap = { selected.value = !wasSelected },
                        onHold = { if (!wasSelected) selected.value = true },
                    ),
                )
            }
        }
        waitFor(millis = 200) { false }
        tap(y = 20, holdMillis = 800)
        assertTrue(selected.value)
        tap(y = 20)
        assertFalse(selected.value)
        assertEquals(0, outsideTaps)
    }

    @Test
    fun `outside the example no hint comes up`() {
        show(enabled = false) { Target(TutorialStep.SKILL) }
        assertFalse(waitFor(millis = 1500) { controller.step.value != null })
        assertTrue(TutorialChain.ME in controller.pending.value)
    }
}
