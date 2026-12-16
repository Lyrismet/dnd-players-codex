package com.lyrismet.incadent.feature.me.presentation

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.testing.WithEmbeddedScreens
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the "me" screen before the player has a character, the free characters and the way to make a new one
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class MePickScreenshotTest {
    private fun capture(
        name: String,
        options: List<MePickOption>,
    ) {
        captureRoboImage("me/$name.png") {
            WithEmbeddedScreens { AppTheme { MeUi(MeState(MeContent.Pick(options, readOnly = false))) } }
        }
    }

    @Test
    fun `the free characters and the button that makes a new one`() {
        capture("pick_free", listOf(MePickOption(1, "Торвальд", "Воин", 3)))
    }

    @Test
    fun `a room where every character is taken offers only a new one`() {
        capture("pick_none_free", emptyList())
    }
}
