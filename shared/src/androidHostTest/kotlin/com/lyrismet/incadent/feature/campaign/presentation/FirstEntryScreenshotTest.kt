package com.lyrismet.incadent.feature.campaign.presentation

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.preferences.AppLanguage
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// both steps of the first launch and the start screen a skipped example leads to
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class FirstEntryScreenshotTest {
    private fun capture(
        name: String,
        step: FirstEntryStep?,
        language: AppLanguage = AppLanguage.RUSSIAN,
    ) = captureRoboImage("campaign/first_entry_$name.png") {
        AppTheme {
            CampaignLibraryUi(CampaignLibraryScreenState(firstEntry = step, isOnboarding = true, language = language))
        }
    }

    @Test
    fun `the language step`() = capture("language", FirstEntryStep.LANGUAGE)

    @Test
    fun `the example step in every language`() =
        AppLanguage.entries.forEach { language ->
            RuntimeEnvironment.setQualifiers("+${language.tag}")
            capture("example_${language.tag}", FirstEntryStep.EXAMPLE, language)
        }

    @Test
    fun `the start screen after skipping`() = capture("skipped", null)

    // a small phone keeps the button on screen and scrolls the list
    @Test
    @Config(qualifiers = "de-w320dp-h480dp-xhdpi")
    fun `the language step on a small phone`() = capture("language_small", FirstEntryStep.LANGUAGE, AppLanguage.GERMAN)

    @Test
    @Config(qualifiers = "de-w320dp-h480dp-xhdpi")
    fun `the example step on a small phone`() = capture("example_small", FirstEntryStep.EXAMPLE, AppLanguage.GERMAN)
}
