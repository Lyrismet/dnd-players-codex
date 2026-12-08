package com.lyrismet.incadent.feature.settings.presentation

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.MentionStyle
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// a phone-sized portrait, the goldens are compared pixel by pixel, run with -ProborazziRecord after a planned change
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class SettingsScreenshotTest {
    @Test
    fun `settings in every accent`() {
        AccentColor.entries.forEach { accent ->
            captureRoboImage("settings/settings_${accent.tag}.png") {
                AppTheme(accent) {
                    SettingsUi(
                        SettingsState(
                            language = AppLanguage.RUSSIAN,
                            languageSheetOpen = false,
                            numbering = SessionNumbering.ROMAN,
                            mentionStyle = MentionStyle.FILLED,
                            accent = accent,
                            followPartyLevel = true,
                            campaignName = "Проклятие Страда",
                            campaignSheet = CampaignSheetState.Hidden,
                            version = "1.0.0",
                            toast = null,
                            pinnedPhraseCount = 3,
                            frequentPhraseCount = 5,
                            phraseSheet = null,
                        ),
                    )
                }
            }
        }
    }
}
