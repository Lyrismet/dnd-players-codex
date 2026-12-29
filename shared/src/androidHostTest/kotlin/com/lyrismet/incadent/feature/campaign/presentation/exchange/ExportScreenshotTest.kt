package com.lyrismet.incadent.feature.campaign.presentation.exchange

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.feature.campaign.domain.model.ExportEstimate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the body alone, a bottom sheet opens in its own window the capture does not see
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class ExportScreenshotTest {
    private val campaign =
        ExportState(
            fileName = "Мира.incadent.json",
            loaded = true,
            campaignName = "Огни Невервинтера",
            recordCount = 12,
            sessionCount = 3,
            estimate = ExportEstimate(textBytes = 24_000, photoBytes = 90_000, photoCount = 2),
            canExport = true,
        )

    @Test
    fun `a character has one line instead of the choices`() =
        capture("export_character", campaign.copy(character = "Мира"))

    @Test
    fun `a campaign keeps its choices`() = capture("export_campaign", campaign)

    private fun capture(
        name: String,
        state: ExportState,
    ) = captureRoboImage("campaign/$name.png") {
        AppTheme {
            Column(
                Modifier.background(AppPalette.Surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) { ExportBody(state) }
        }
    }
}
