package com.lyrismet.incadent.feature.codex.presentation.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.feature.codex.domain.grouping.FactDraft
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private const val LONG_FACT =
    "Видит в темноте на 60 футов. Один раз за короткий отдых может вдохнуть огонь конусом в 15 футов: " +
        "все внутри делают спасбросок Ловкости и получают 2к6 урона огнём, при успехе половину."

// the field of a new fact, one line high while it is short and as high as its text after that
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class FactsEditorScreenshotTest {
    private fun capture(
        name: String,
        draft: FactDraft,
    ) = captureRoboImage("codex/facts_$name.png") {
        AppTheme {
            Box(Modifier.background(AppPalette.Surface).padding(16.dp)) {
                FactsEditor(listOf("Не горит", LONG_FACT), draft, FeaturesSheetActions({}, {}, {}, { _, _ -> }, {}))
            }
        }
    }

    @Test
    fun `an empty field is one line high`() = capture("empty", FactDraft())

    @Test
    fun `a long text grows the field and keeps the button at the last line`() = capture("long", FactDraft(LONG_FACT))

    @Test
    fun `a tapped fact is in the field with its chip marked`() = capture("editing", FactDraft().tapped("Не горит"))
}
