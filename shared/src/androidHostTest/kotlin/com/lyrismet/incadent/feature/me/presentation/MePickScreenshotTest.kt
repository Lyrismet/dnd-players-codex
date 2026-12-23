package com.lyrismet.incadent.feature.me.presentation

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the "me" screen before the player has a character, the party to pick from and the way to make a new one
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class MePickScreenshotTest {
    private fun capture(
        name: String,
        options: List<MePickOption>,
    ) {
        captureRoboImage("me/$name.png") {
            AppTheme { MeUi(MeState(MeContent.Pick(options, readOnly = false))) }
        }
    }

    @Test
    fun `the party and the button that makes a new character`() {
        capture("pick_free", listOf(MePickOption(1, "Торвальд", "Воин", 3)))
    }

    @Test
    fun `an empty party offers only a new character`() {
        capture("pick_none_free", emptyList())
    }
}
