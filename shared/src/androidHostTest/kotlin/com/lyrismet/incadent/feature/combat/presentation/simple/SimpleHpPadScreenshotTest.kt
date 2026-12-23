package com.lyrismet.incadent.feature.combat.presentation.simple

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.feature.combat.presentation.prep.HpMode
import com.lyrismet.incadent.feature.combat.presentation.prep.HpPadState
import com.lyrismet.incadent.feature.combat.presentation.round.HpPadContent
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the keypad of "Урон" in the simple fight sums several numbers with "+", drawn through the pad of the fight
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class SimpleHpPadScreenshotTest {
    @Test
    fun `damage pad with a sum`() {
        captureRoboImage("combat/simple_hp_pad_sum.png") {
            AppTheme {
                HpPadContent(
                    pad =
                        HpPadState(
                            name = "Лира",
                            mode = HpMode.HP,
                            result = "14",
                            preview = "Сейчас 22 из 28",
                            canApply = true,
                            modesVisible = false,
                            expr = "7 + 4 + 3",
                            withPlus = true,
                        ),
                    send = {},
                    overline = "Урон",
                )
            }
        }
    }
}
