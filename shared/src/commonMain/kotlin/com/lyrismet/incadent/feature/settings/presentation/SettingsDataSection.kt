package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppIconListRow
import com.lyrismet.incadent.core.designsystem.component.AppListRow
import com.lyrismet.incadent.core.designsystem.component.AppSwitch
import com.lyrismet.incadent.core.designsystem.component.ExportIcon
import com.lyrismet.incadent.core.designsystem.component.ImportIcon
import com.lyrismet.incadent.core.preferences.CloudCopy
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.settings_data_cloud_no_photos_hint
import incadent.shared.generated.resources.settings_data_cloud_over_hint
import incadent.shared.generated.resources.settings_data_cloud_still_over_hint
import incadent.shared.generated.resources.settings_data_cloud_title
import incadent.shared.generated.resources.settings_data_export_hint
import incadent.shared.generated.resources.settings_data_export_title
import incadent.shared.generated.resources.settings_data_import_hint
import incadent.shared.generated.resources.settings_data_import_title
import incadent.shared.generated.resources.settings_data_undo_import_hint
import incadent.shared.generated.resources.settings_data_undo_import_title
import incadent.shared.generated.resources.settings_section_data
import org.jetbrains.compose.resources.stringResource

/** the "ДАННЫЕ" group: the campaign goes out to a file and comes back from one */
@Composable
internal fun DataSection(
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onUndoImportClick: (() -> Unit)?,
    cloudCopy: CloudCopy,
    onWithoutPhotosToggle: (Boolean) -> Unit,
) {
    SettingsGroup(overline = stringResource(Res.string.settings_section_data), topSpacing = 12.dp) {
        AppIconListRow(
            title = stringResource(Res.string.settings_data_export_title),
            subtitle = stringResource(Res.string.settings_data_export_hint),
            icon = ExportIcon,
            onClick = onExportClick,
        )
        AppDivider()
        AppIconListRow(
            title = stringResource(Res.string.settings_data_import_title),
            subtitle = stringResource(Res.string.settings_data_import_hint),
            icon = ImportIcon,
            onClick = onImportClick,
        )
        onUndoImportClick?.let {
            AppDivider()
            AppIconListRow(
                title = stringResource(Res.string.settings_data_undo_import_title),
                subtitle = stringResource(Res.string.settings_data_undo_import_hint),
                icon = ImportIcon,
                onClick = it,
            )
        }
        if (cloudCopy.overLimit || cloudCopy.withoutPhotos) {
            AppDivider()
            CloudCopyRow(cloudCopy, onWithoutPhotosToggle)
        }
    }
}

/** the limit of the system cloud copy and the switch that leaves the photos out of it */
@Composable
private fun CloudCopyRow(
    cloudCopy: CloudCopy,
    onWithoutPhotosToggle: (Boolean) -> Unit,
) {
    val hint =
        when {
            !cloudCopy.overLimit -> Res.string.settings_data_cloud_no_photos_hint
            cloudCopy.withoutPhotos -> Res.string.settings_data_cloud_still_over_hint
            else -> Res.string.settings_data_cloud_over_hint
        }
    AppListRow(title = stringResource(Res.string.settings_data_cloud_title), subtitle = stringResource(hint)) {
        AppSwitch(checked = cloudCopy.withoutPhotos, onCheckedChange = onWithoutPhotosToggle)
    }
}
