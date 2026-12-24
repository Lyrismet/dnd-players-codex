package com.lyrismet.incadent.feature.combat.presentation.simple

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the bottom panel of the simple fight on a narrow phone, no label is cut
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SimpleActionPanelScreenshotTest {
    private fun capture(name: String) {
        captureRoboImage("combat/$name.png") {
            AppTheme { ActionPanel(SimpleCombatState(isLoading = false, round = 1)) }
        }
    }

    @Test
    @Config(qualifiers = "ru-w360dp-h640dp-xhdpi")
    fun `russian labels fit a narrow phone`() = capture("simple_panel_narrow_ru")

    @Test
    @Config(qualifiers = "de-w360dp-h640dp-xhdpi")
    fun `german labels fit a narrow phone`() = capture("simple_panel_narrow_de")
}
