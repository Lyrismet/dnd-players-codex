package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.MagicPreview
import com.lyrismet.incadent.core.designsystem.palette
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.MagicColor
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

    // the sheet's preview and swatches, the bottom sheet itself opens in its own window the capture does not see
    @Test
    fun `magic colour preview in every colour`() {
        MagicColor.entries.forEach { magic ->
            captureRoboImage("settings/magic_${magic.tag}.png") {
                AppTheme {
                    Column(Modifier.background(AppPalette.Surface).padding(16.dp)) {
                        MagicPreview(magic) { MagicPreviewCard() }
                        ColorChoiceRow(
                            choices = MagicColor.entries.map { ColorChoice(it, it.palette.cell, it.tag) },
                            selected = magic,
                            onSelect = {},
                        )
                    }
                }
            }
        }
    }
}
