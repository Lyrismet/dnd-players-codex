package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.core.designsystem.component.AppNameSheet
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.settings_rename_placeholder
import incadent.shared.generated.resources.settings_rename_save
import incadent.shared.generated.resources.settings_rename_title
import incadent.shared.generated.resources.settings_section_campaign
import org.jetbrains.compose.resources.stringResource

/** the campaign rename sheet - save is disabled and refused while the draft is blank */
@Composable
fun CampaignRenameSheet(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppNameSheet(
        overline = stringResource(Res.string.settings_section_campaign),
        title = stringResource(Res.string.settings_rename_title),
        name = draft,
        onNameChange = onDraftChange,
        placeholder = stringResource(Res.string.settings_rename_placeholder),
        saveLabel = stringResource(Res.string.settings_rename_save),
        canSave = savableCampaignName(draft) != null,
        onSave = onSave,
        onDismiss = onDismiss,
    )
}
