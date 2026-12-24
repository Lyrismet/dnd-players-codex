package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.AppCells
import com.lyrismet.incadent.core.designsystem.component.CellSize
import com.lyrismet.incadent.core.designsystem.component.CellTone
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.CloudCopy
import com.lyrismet.incadent.core.preferences.MagicColor
import com.lyrismet.incadent.core.preferences.MentionStyle
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.feature.campaign.data.remote.TestAccount
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountContent
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountSheet
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountState
import com.lyrismet.incadent.feature.campaign.presentation.account.CharacterFile
import com.lyrismet.incadent.feature.campaign.presentation.account.SignInContent
import com.lyrismet.incadent.feature.campaign.presentation.account.SignOutContent
import com.lyrismet.incadent.feature.campaign.presentation.account.SignOutFacts
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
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
            captureRoboImage("settings/settings_${accent.tag}.png") { Settings(accent) }
        }
    }

    // the longest words of the new languages must fit the rows, one golden per language
    @Test
    fun `settings in every new language`() {
        AppLanguage.entries.filter { it != AppLanguage.RUSSIAN && it != AppLanguage.ENGLISH }.forEach { language ->
            RuntimeEnvironment.setQualifiers("+${language.tag}")
            captureRoboImage("settings/settings_lang_${language.tag}.png") { Settings(language = language) }
        }
    }

    @Test
    fun `settings with the play together group`() {
        captureRoboImage("settings/settings_signed_out.png") { Settings(account = AccountState.SignedOut) }
        captureRoboImage("settings/settings_signed_in.png") {
            Settings(account = AccountState.SignedIn(TestAccount, canCreateRooms = true))
        }
    }

    // the busy sheet has a spinning loader, a frame of it differs on every run, so it is covered by AccountControllerTest
    @Test
    fun `sign in and account sheets`() {
        listOf(
            "default" to AccountSheet.SignIn(),
            "failed" to AccountSheet.SignIn(failed = true),
        ).forEach { (tag, sheet) ->
            captureRoboImage("settings/sign_in_$tag.png") { SheetBody { SignInContent(sheet, onEvent = {}) } }
        }
        captureRoboImage("settings/account.png") {
            SheetBody { AccountContent(AccountState.SignedIn(TestAccount, canCreateRooms = true), onEvent = {}) }
        }
    }

    // the three answers of 16c, the sheet in the account, the sheet only here with its export, changes not sent
    @Test
    fun `sign out question`() {
        val rooms = listOf("Морской дракон", "Тени Вельмара")
        listOf(
            "saved" to (SignOutFacts(rooms) to true),
            "sheet_here" to (SignOutFacts(rooms, export = CharacterFile("c1", 1)) to false),
            "unsent" to (SignOutFacts(rooms, unsent = 3) to true),
        ).forEach { (tag, case) ->
            captureRoboImage("settings/sign_out_$tag.png") {
                SheetBody { SignOutContent(case.first, case.second, onEvent = {}, modifier = Modifier.padding(20.dp)) }
            }
        }
    }

    @Composable
    private fun SheetBody(content: @Composable () -> Unit) {
        AppTheme { Column(Modifier.background(AppPalette.Surface)) { content() } }
    }

    @Test
    fun `cloud copy over the limit in every state`() {
        listOf(
            "over" to CloudCopy(overLimit = true),
            "no_photos" to CloudCopy(withoutPhotos = true),
            "still_over" to CloudCopy(overLimit = true, withoutPhotos = true),
        ).forEach { (name, copy) ->
            captureRoboImage("settings/settings_cloud_$name.png") { Settings(cloudCopy = copy) }
        }
    }

    // the longest texts of the row, one golden per language
    @Test
    fun `cloud copy still over the limit in every new language`() {
        AppLanguage.entries.filter { it != AppLanguage.RUSSIAN }.forEach { language ->
            RuntimeEnvironment.setQualifiers("+${language.tag}")
            captureRoboImage("settings/settings_cloud_lang_${language.tag}.png") {
                Settings(language = language, cloudCopy = CloudCopy(overLimit = true, withoutPhotos = true))
            }
        }
    }

    @Composable
    private fun Settings(
        accent: AccentColor = AccentColor.GOLD,
        language: AppLanguage = AppLanguage.RUSSIAN,
        account: AccountState = AccountState.Hidden,
        cloudCopy: CloudCopy = CloudCopy(),
    ) {
        AppTheme(accent) {
            SettingsUi(
                SettingsState(
                    language = language,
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
                    account = account,
                    cloudCopy = cloudCopy,
                ),
            )
        }
    }

    // the sheet body, the bottom sheet itself opens in its own window the capture does not see
    @Test
    fun `magic colour sheet in every colour`() {
        MagicColor.entries.forEach { magic ->
            captureRoboImage("settings/magic_${magic.tag}.png") {
                SheetBody { MagicColorPicker(magic, onPick = {}, onApply = {}, onDismiss = {}) }
            }
        }
    }

    // spell cells follow the magic colour, resource cells stay gold
    @Test
    fun `spell and resource cells in every magic colour`() {
        MagicColor.entries.forEach { magic ->
            captureRoboImage("settings/cells_${magic.tag}.png") {
                AppTheme(magic = magic) {
                    Column(Modifier.background(AppPalette.Surface).padding(16.dp)) {
                        AppCells(total = 4, filled = 2, size = CellSize.Big)
                        AppCells(total = 3, filled = 2, size = CellSize.Medium, tone = CellTone.Gold)
                    }
                }
            }
        }
    }
}
