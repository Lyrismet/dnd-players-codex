package com.lyrismet.incadent.feature.campaign.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.BrandMark
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.language.LanguageList
import com.lyrismet.incadent.core.language.LanguageSheetEvent
import com.lyrismet.incadent.core.preferences.AppLanguage
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.first_entry_continue
import incadent.shared.generated.resources.first_entry_language_title
import incadent.shared.generated.resources.first_entry_lead
import incadent.shared.generated.resources.first_entry_note
import incadent.shared.generated.resources.first_entry_open
import incadent.shared.generated.resources.first_entry_skip
import incadent.shared.generated.resources.first_entry_title
import org.jetbrains.compose.resources.stringResource

/** renders one step of the first launch */
@Composable
internal fun FirstEntryContent(
    step: FirstEntryStep,
    language: AppLanguage,
    onEvent: (CampaignLibraryEvent) -> Unit,
) {
    when (step) {
        FirstEntryStep.LANGUAGE -> LanguageStep(language, onEvent)
        FirstEntryStep.EXAMPLE -> ExampleStep(onEvent)
    }
}

@Composable
private fun LanguageStep(
    language: AppLanguage,
    onEvent: (CampaignLibraryEvent) -> Unit,
) {
    StepPage(
        actions = {
            FormPrimaryButton(
                text = stringResource(Res.string.first_entry_continue),
                onClick = { onEvent(CampaignLibraryEvent.FirstEntryStepRequested(FirstEntryStep.EXAMPLE)) },
            )
        },
    ) {
        BrandMark(size = 48.dp)
        StepTitle(stringResource(Res.string.first_entry_language_title))
        LanguageList(
            selected = language,
            onSelect = { onEvent(CampaignLibraryEvent.LanguageSheet(LanguageSheetEvent.Selected(it))) },
            modifier = Modifier.padding(top = 10.dp),
            background = AppPalette.Surface,
        )
    }
}

@Composable
private fun ExampleStep(onEvent: (CampaignLibraryEvent) -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = { onEvent(CampaignLibraryEvent.FirstEntryStepRequested(FirstEntryStep.LANGUAGE)) },
    )
    StepPage(
        actions = {
            FormPrimaryButton(
                text = stringResource(Res.string.first_entry_open),
                onClick = { onEvent(CampaignLibraryEvent.ExampleRequested) },
            )
            AppButton(
                text = stringResource(Res.string.first_entry_skip),
                onClick = { onEvent(CampaignLibraryEvent.ExampleSkipped) },
                modifier = Modifier.fillMaxWidth(),
                tone = ButtonTone.Neutral,
                variant = ButtonVariant.Ghost,
                size = ButtonSize.Large,
            )
            Text(
                text = stringResource(Res.string.first_entry_note),
                modifier = Modifier.fillMaxWidth(),
                fontSize = AppFontSize.Small,
                lineHeight = 18.sp,
                color = AppPalette.TextTertiary,
                textAlign = TextAlign.Center,
            )
        },
    ) {
        BrandMark(size = 64.dp)
        StepTitle(stringResource(Res.string.first_entry_title), Modifier.padding(top = 10.dp))
        Text(
            text = stringResource(Res.string.first_entry_lead),
            modifier = Modifier.padding(horizontal = 12.dp),
            color = AppPalette.TextMuted,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = AppFontSize.MediumPlus, lineHeight = 22.sp),
        )
    }
}

@Composable
private fun StepPage(
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = actions,
        )
    }
}

@Composable
private fun StepTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.displayLarge,
        color = AppPalette.TextHeading,
        textAlign = TextAlign.Center,
    )
}
