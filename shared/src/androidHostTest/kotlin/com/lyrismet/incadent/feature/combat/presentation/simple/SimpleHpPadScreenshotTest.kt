package com.lyrismet.incadent.feature.combat.presentation.simple

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.NumberPadSheet
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the keypad of "Урон" in the simple fight sums several numbers with "+"
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class SimpleHpPadScreenshotTest {
    @Test
    fun `damage pad with a sum`() {
        captureRoboImage("combat/simple_hp_pad_sum.png") {
            AppTheme {
                NumberPadSheet(
                    overline = "Урон",
                    title = "Лира",
                    expr = "7 + 4 + 3",
                    result = "14",
                    rangeHint = "Сейчас 22 из 28",
                    applyLabel = "Применить",
                    applyEnabled = true,
                    onDigit = {},
                    onBackspace = {},
                    onClear = {},
                    onApply = {},
                    onClose = {},
                    onPlus = {},
                )
            }
        }
    }
}
