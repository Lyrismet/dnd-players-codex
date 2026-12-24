package com.lyrismet.incadent.feature.combat.presentation.list

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the dice button sits right of the campaign pill, a long campaign name gives way to it
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w360dp-h640dp-xhdpi")
class CombatListHeaderScreenshotTest {
    @Test
    fun `the dice button next to a long campaign name`() {
        captureRoboImage("combat/list_dice_button.png") {
            AppTheme {
                CombatListUi(
                    CombatListState(isLoading = false, campaignName = "Пример · Тени над бродом у старой мельницы"),
                )
            }
        }
    }
}
