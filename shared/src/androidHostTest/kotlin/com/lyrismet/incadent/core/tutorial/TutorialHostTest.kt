package com.lyrismet.incadent.core.tutorial

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.russhwolf.settings.MapSettings
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FRAME_MILLIS = 16L
private const val PATIENCE_MILLIS = 15_000L

// when a hint comes up by itself and when it gives way, on a real composition
@RunWith(RobolectricTestRunner::class)
class TutorialHostTest {
    private val controller = TutorialController(MapSettings())

    private fun show(
        enabled: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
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
    fun `a chain starts from its first hint even when only the second is in sight`() {
        show { Target(TutorialStep.SESSION_SWIPE) }
        waitForStep(TutorialStep.LIVE_SESSION)
        // nothing brought the first one back, so it gives way
        waitForStep(TutorialStep.SESSION_SWIPE)
    }

    @Test
    fun `outside the example no hint comes up`() {
        show(enabled = false) { Target(TutorialStep.SKILL) }
        assertFalse(waitFor(millis = 1500) { controller.step.value != null })
        assertTrue(TutorialChain.ME in controller.pending.value)
    }
}
