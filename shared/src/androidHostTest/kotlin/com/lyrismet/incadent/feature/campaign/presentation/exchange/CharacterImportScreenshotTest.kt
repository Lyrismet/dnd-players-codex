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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the body alone, a bottom sheet opens in its own window the capture does not see
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class CharacterImportScreenshotTest {
    @Test
    fun `a new character`() = capture("new", CharacterMatch.NEW)

    @Test
    fun `a namesake in the campaign`() = capture("namesake", CharacterMatch.NAMESAKE)

    @Test
    fun `the same character in the campaign`() = capture("same", CharacterMatch.SAME)

    @Test
    fun `no campaign to add the character to`() = capture("no_campaign", CharacterMatch.NEW, ImportDestination.NEW)

    private fun capture(
        name: String,
        match: CharacterMatch,
        destination: ImportDestination = ImportDestination.CURRENT,
    ) = captureRoboImage("campaign/import_character_$name.png") {
        val same = match == CharacterMatch.SAME
        AppTheme {
            Column(
                Modifier.background(AppPalette.Surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CharacterImportStep(
                    ImportState(
                        step = ImportStep.Preview,
                        fileName = "Мира.incadent.json",
                        fileBytes = 24_000,
                        campaignTitle = "Мира",
                        characterFile = true,
                        currentName = "Огни Невервинтера",
                        destination = destination,
                        character = CharacterImport(match, replace = same, takeAsMine = true, ownCopy = same),
                    ),
                )
            }
        }
    }
}
