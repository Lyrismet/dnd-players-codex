package com.lyrismet.incadent.core.language

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppIconListRow
import com.lyrismet.incadent.core.designsystem.component.AppSearchField
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppTitleDescription
import com.lyrismet.incadent.core.designsystem.component.RadioDot
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.parchmentStrokeIcon
import com.lyrismet.incadent.core.preferences.AppLanguage
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.settings_language_de
import incadent.shared.generated.resources.settings_language_de_sub
import incadent.shared.generated.resources.settings_language_empty
import incadent.shared.generated.resources.settings_language_en
import incadent.shared.generated.resources.settings_language_en_sub
import incadent.shared.generated.resources.settings_language_es
import incadent.shared.generated.resources.settings_language_es_sub
import incadent.shared.generated.resources.settings_language_footnote
import incadent.shared.generated.resources.settings_language_pl
import incadent.shared.generated.resources.settings_language_pl_sub
import incadent.shared.generated.resources.settings_language_pt
import incadent.shared.generated.resources.settings_language_pt_sub
import incadent.shared.generated.resources.settings_language_ru
import incadent.shared.generated.resources.settings_language_ru_sub
import incadent.shared.generated.resources.settings_language_search
import incadent.shared.generated.resources.settings_language_title
import incadent.shared.generated.resources.settings_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LanguageRow(
    title: String,
    description: String,
    current: String,
    onClick: () -> Unit,
) {
    AppIconListRow(title = title, subtitle = description, value = current, icon = GlobeIcon, onClick = onClick)
}

// the mockup's globe - a circle, the equator and a meridian lens, 1.6 strokes on a 24 grid
internal val GlobeIcon: ImageVector =
    parchmentStrokeIcon(
        "Globe",
        "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0z",
        "M3 12h18",
        "M12 3c2.6 2.6 3.8 5.6 3.8 9s-1.2 6.4-3.8 9c-2.6-2.6-3.8-5.6-3.8-9S9.4 5.6 12 3z",
    )

/** the app's languages in a searchable sheet - the list is [AppLanguage.entries], so a new one shows up alone */
@Composable
internal fun LanguageSheet(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val rows =
        languageOptions()
            .filter { query.isBlank() || "${it.name} ${it.sub}".contains(query.trim(), ignoreCase = true) }
    AppBottomSheet(onDismissRequest = onDismiss) {
        AppSheetColumn(spacing = 14.dp) {
            AppSheetHeader(
                overline = stringResource(Res.string.settings_title),
                title = stringResource(Res.string.settings_language_title),
                onClose = onDismiss,
            )
            AppSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = stringResource(Res.string.settings_language_search),
                height = 44.dp,
                textSize = AppFontSize.Medium,
                background = AppPalette.Background,
            )
            if (rows.isEmpty()) {
                Text(
                    stringResource(Res.string.settings_language_empty),
                    modifier = Modifier.padding(2.dp),
                    fontSize = AppFontSize.Body,
                    color = AppPalette.TextTertiary,
                )
            } else {
                LanguageList(selected, onSelect, rows = rows)
            }
            Text(
                stringResource(Res.string.settings_language_footnote),
                fontSize = AppFontSize.Small,
                lineHeight = FootnoteLineHeight,
                color = AppPalette.TextTertiary,
            )
        }
    }
}

private val FootnoteLineHeight = 18.6.sp
private val ListShape = AppShapes.Card

internal class LanguageOption(
    val language: AppLanguage,
    val name: String,
    val sub: String,
)

@Composable
private fun languageOptions(): List<LanguageOption> =
    AppLanguage.entries.map { LanguageOption(it, it.label(), it.subLabel()) }

/** the languages in a card with the picked one marked, the body of the sheet and of the first launch */
@Composable
internal fun LanguageList(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    rows: List<LanguageOption> = languageOptions(),
    background: Color = AppPalette.Background,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .appCard(shape = ListShape, background = background)
                .padding(horizontal = 14.dp, vertical = 2.dp),
    ) {
        rows.forEachIndexed { index, row ->
            if (index > 0) AppDivider(color = AppPalette.SurfacePopover)
            LanguageOptionRow(row, row.language == selected) { onSelect(row.language) }
        }
    }
}

@Composable
private fun LanguageOptionRow(
    row: LanguageOption,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 54.dp)
                .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppTitleDescription(
            title = row.name,
            description = row.sub,
            modifier = Modifier.weight(1f),
            titleStyle = AppText.rowTitle.copy(fontSize = AppFontSize.Large),
            titleColor = AppPalette.TextHeading,
        )
        RadioDot(isSelected)
    }
}

// the other script's name, so a reader of that language still recognises the row
@Composable
private fun AppLanguage.subLabel(): String =
    when (this) {
        AppLanguage.RUSSIAN -> stringResource(Res.string.settings_language_ru_sub)
        AppLanguage.ENGLISH -> stringResource(Res.string.settings_language_en_sub)
        AppLanguage.SPANISH -> stringResource(Res.string.settings_language_es_sub)
        AppLanguage.PORTUGUESE -> stringResource(Res.string.settings_language_pt_sub)
        AppLanguage.GERMAN -> stringResource(Res.string.settings_language_de_sub)
        AppLanguage.POLISH -> stringResource(Res.string.settings_language_pl_sub)
    }

@Composable
internal fun AppLanguage.label(): String =
    when (this) {
        AppLanguage.RUSSIAN -> stringResource(Res.string.settings_language_ru)
        AppLanguage.ENGLISH -> stringResource(Res.string.settings_language_en)
        AppLanguage.SPANISH -> stringResource(Res.string.settings_language_es)
        AppLanguage.PORTUGUESE -> stringResource(Res.string.settings_language_pt)
        AppLanguage.GERMAN -> stringResource(Res.string.settings_language_de)
        AppLanguage.POLISH -> stringResource(Res.string.settings_language_pl)
    }
