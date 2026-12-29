package com.lyrismet.incadent.feature.me.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class MeMenuScreenshotTest {
    @Test
    fun `the menu offers the character file next to the other items`() = capture("menu", readOnly = false)

    @Test
    fun `an archived campaign keeps only the character file`() = capture("menu_archived", readOnly = true)

    private fun capture(
        name: String,
        readOnly: Boolean,
    ) = captureRoboImage("me/$name.png") {
        AppTheme {
            Box(Modifier.background(AppPalette.Background).padding(16.dp)) {
                MeMenu(readOnly, spellsHidden = false, canLevelUp = true) {}
            }
        }
    }
}
