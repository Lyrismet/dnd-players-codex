package com.lyrismet.incadent.feature.campaign.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppListCard
import com.lyrismet.incadent.core.designsystem.component.AppListRow
import com.lyrismet.incadent.core.designsystem.component.AppTitleDescription
import com.lyrismet.incadent.core.designsystem.component.AppToast
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.DiamondOutline
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.HeaderDivider
import com.lyrismet.incadent.core.designsystem.component.IconBadge
import com.lyrismet.incadent.core.designsystem.component.PeopleIcon
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.floatingBarAnchor
import com.lyrismet.incadent.core.language.GlobeIcon
import com.lyrismet.incadent.core.language.LanguageSheet
import com.lyrismet.incadent.core.language.LanguageSheetEvent
import com.lyrismet.incadent.core.language.label
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSections
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheets
import com.lyrismet.incadent.feature.campaign.presentation.sheet.PlayTogether
import com.lyrismet.incadent.feature.campaign.presentation.sheet.rememberImportPicker
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.campaign_import_from_file
import incadent.shared.generated.resources.campaign_library_title
import incadent.shared.generated.resources.campaign_new
import incadent.shared.generated.resources.campaign_onboarding_codex_text
import incadent.shared.generated.resources.campaign_onboarding_codex_title
import incadent.shared.generated.resources.campaign_onboarding_combat_text
import incadent.shared.generated.resources.campaign_onboarding_combat_title
import incadent.shared.generated.resources.campaign_onboarding_lead
import incadent.shared.generated.resources.campaign_onboarding_notes_text
import incadent.shared.generated.resources.campaign_onboarding_notes_title
import incadent.shared.generated.resources.campaign_onboarding_sign_in
import incadent.shared.generated.resources.campaign_onboarding_title
import incadent.shared.generated.resources.room_have_code
import incadent.shared.generated.resources.room_onboarding_text
import incadent.shared.generated.resources.room_onboarding_title
import incadent.shared.generated.resources.settings_language_title
import incadent.shared.generated.resources.splash_app_name
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** renders the first-launch intro or the campaign list, with the create sheet over either */
@Composable
fun CampaignLibraryUi(
    state: CampaignLibraryScreenState,
    modifier: Modifier = Modifier,
) {
    val sink = { event: CampaignSheetEvent -> state.eventSink(CampaignLibraryEvent.CampaignSheet(event)) }
    val together = state.library.playTogether != PlayTogether.HIDDEN
    Scaffold(modifier = modifier) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    if (state.isOnboarding) {
                        OnboardingBody(together = together)
                    } else {
                        LibraryBody(state, sink)
                    }
                }
                // only the campaign list has the rule above its button, the first launch is a bare page
                if (!state.isOnboarding) AppDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 34.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (state.isOnboarding) {
                        OnboardingLanguageRow(state.language) {
                            state.eventSink(CampaignLibraryEvent.LanguageSheet(LanguageSheetEvent.Opened))
                        }
                    }
                    FormPrimaryButton(
                        text = stringResource(Res.string.campaign_new),
                        onClick = { sink(CampaignSheetEvent.NewCampaignClicked) },
                    )
                    if (together) {
                        WideGhostButton(stringResource(Res.string.room_have_code)) {
                            sink(CampaignSheetEvent.Room(RoomEvent.JoinClicked))
                        }
                    }
                    // a new phone of an account gets its campaigns back once signed in
                    if (state.isOnboarding && state.library.signedOut) {
                        WideGhostButton(stringResource(Res.string.campaign_onboarding_sign_in)) {
                            sink(CampaignSheetEvent.Room(RoomEvent.SignInOpened))
                        }
                    }
                    WideGhostButton(stringResource(Res.string.campaign_import_from_file), rememberImportPicker(sink))
                }
            }
            AppToast(
                text = state.toast,
                modifier = floatingBarAnchor(bottomInset = 96.dp),
            )
        }
    }
    CampaignSheets(state.sheet, sink)
    if (state.languageSheetOpen) {
        LanguageSheet(
            selected = state.language,
            onSelect = { state.eventSink(CampaignLibraryEvent.LanguageSheet(LanguageSheetEvent.Selected(it))) },
            onDismiss = { state.eventSink(CampaignLibraryEvent.LanguageSheet(LanguageSheetEvent.Dismissed)) },
        )
    }
}

@Composable
private fun ColumnScope.LibraryBody(
    state: CampaignLibraryScreenState,
    sink: (CampaignSheetEvent) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 20.dp).padding(top = 6.dp, bottom = 14.dp)) {
        SectionOverline(text = stringResource(Res.string.splash_app_name), modifier = Modifier.height(32.dp))
        Text(
            text = stringResource(Res.string.campaign_library_title),
            style = MaterialTheme.typography.displayLarge,
            color = AppPalette.TextHeading,
        )
        HeaderDivider(modifier = Modifier.padding(top = 12.dp))
    }
    CampaignSections(
        library = state.library,
        onOpen = { sink(CampaignSheetEvent.CampaignClicked(it)) },
        onExport = { sink(CampaignSheetEvent.ExportClicked(it)) },
        modifier = Modifier.padding(horizontal = 16.dp),
        showEmptyLiveHint = true,
    )
}

@Composable
private fun ColumnScope.OnboardingBody(together: Boolean) {
    Column(modifier = Modifier.padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 6.dp)) {
        // the mockup sets the name 4px above the title, with no 32px header slot around it
        SectionOverline(text = stringResource(Res.string.splash_app_name))
        Text(
            text = stringResource(Res.string.campaign_onboarding_title),
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.displayLarge,
            color = AppPalette.TextHeading,
        )
        Text(
            text = stringResource(Res.string.campaign_onboarding_lead),
            modifier = Modifier.padding(top = 8.dp),
            color = AppPalette.TextMuted,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = AppFontSize.MediumPlus, lineHeight = 22.sp),
        )
    }
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OnboardingCard(Res.string.campaign_onboarding_notes_title, Res.string.campaign_onboarding_notes_text) {
            Box(
                Modifier
                    .size(width = 12.dp, height = 15.dp)
                    .border(1.6.dp, AppPalette.GoldBright, RoundedCornerShape(2.dp)),
            )
        }
        OnboardingCard(Res.string.campaign_onboarding_codex_title, Res.string.campaign_onboarding_codex_text) {
            DiamondOutline(size = 10.dp, color = AppPalette.GoldBright, strokeWidth = 1.6.dp)
        }
        OnboardingCard(Res.string.campaign_onboarding_combat_title, Res.string.campaign_onboarding_combat_text) {
            Box(Modifier.size(14.dp).border(1.6.dp, AppPalette.GoldBright, CircleShape))
        }
        // the blue of the room mark, a newcomer mostly comes invited by a friend
        if (together) {
            OnboardingCard(Res.string.room_onboarding_title, Res.string.room_onboarding_text, AppPalette.Azure) {
                Icon(PeopleIcon, contentDescription = null, tint = AppPalette.Azure, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun OnboardingCard(
    title: StringResource,
    text: StringResource,
    accent: Color? = null,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(
                    AppShapes.Card,
                    accent?.copy(alpha = 0.06f) ?: AppPalette.Surface,
                    accent?.copy(alpha = 0.35f) ?: AppPalette.BorderSubtle,
                ).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(size = 32.dp, shape = AppShapes.Tile, background = AppPalette.SurfacePopover) { icon() }
        AppTitleDescription(
            title = stringResource(title),
            description = stringResource(text),
            titleStyle = MaterialTheme.typography.titleSmall.copy(fontSize = AppFontSize.MediumPlus),
            titleColor = AppPalette.TextHeading,
        )
    }
}

/** the "Язык интерфейса" row above the create button of the first launch */
@Composable
private fun OnboardingLanguageRow(
    language: AppLanguage,
    onClick: () -> Unit,
) {
    AppListCard {
        AppListRow(
            title = stringResource(Res.string.settings_language_title),
            value = language.label(),
            onClick = onClick,
            minHeight = 48.dp,
            leading = { Image(imageVector = GlobeIcon, contentDescription = null, modifier = Modifier.size(16.dp)) },
        )
    }
}

@Composable
private fun WideGhostButton(
    text: String,
    onClick: () -> Unit,
) {
    AppButton(
        text = text,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        tone = ButtonTone.Neutral,
        variant = ButtonVariant.Ghost,
        size = ButtonSize.Large,
    )
}
