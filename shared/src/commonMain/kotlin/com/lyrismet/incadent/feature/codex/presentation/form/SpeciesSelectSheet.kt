package com.lyrismet.incadent.feature.codex.presentation.form

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppSelectSheetContent
import com.lyrismet.incadent.core.designsystem.component.AppSelectTexts
import com.lyrismet.incadent.core.designsystem.component.icons.entity.icon
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.selectlist.SelectOption
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.domain.grouping.srdNotAdded
import com.lyrismet.incadent.feature.codex.domain.model.Species
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.codex_entry_label_species
import incadent.shared.generated.resources.codex_species_group_own
import incadent.shared.generated.resources.codex_species_group_srd
import incadent.shared.generated.resources.codex_species_select_clear
import incadent.shared.generated.resources.codex_species_select_create
import incadent.shared.generated.resources.codex_species_select_done
import incadent.shared.generated.resources.codex_species_select_empty
import incadent.shared.generated.resources.codex_species_select_multi_hint
import incadent.shared.generated.resources.codex_species_select_search
import org.jetbrains.compose.resources.stringResource

/** the species select as a sheet over the npc form, an empty answer clears the link */
@Composable
internal fun SpeciesSelectSheet(
    select: SpeciesSelectState,
    onChoose: (List<Long>) -> Unit,
    onSrdChoose: (SrdSuggestion) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val texts =
        AppSelectTexts(
            title = stringResource(Res.string.codex_entry_label_species),
            searchPlaceholder = stringResource(Res.string.codex_species_select_search),
            emptyText = stringResource(Res.string.codex_species_select_empty),
            multiHint = stringResource(Res.string.codex_species_select_multi_hint),
            clearLabel = stringResource(Res.string.codex_species_select_clear),
            doneLabel = { count -> stringResource(Res.string.codex_species_select_done, count) },
            createLabel = { query -> stringResource(Res.string.codex_species_select_create, query) },
        )
    AppBottomSheet(onDismissRequest = onDismiss) {
        AppSelectSheetContent(
            texts = texts,
            options = select.options,
            selectedIds = select.selectedIds,
            multi = false,
            onConfirm = { ids ->
                val srd = ids.firstNotNullOfOrNull { select.srd[it] }
                if (srd != null) onSrdChoose(srd) else onChoose(ids.toList())
            },
            leadingIcon = EntityKind.SPECIES.icon(),
            onCreate = { name, _ -> onCreate(name) },
        )
    }
}

/** the species the sheet offers - the ones in the bestiary, then the built-in names not added yet */
@Composable
internal fun speciesSelectState(
    species: List<Species>,
    selectedId: Long?,
    language: AppLanguage,
): SpeciesSelectState {
    val ownGroup = stringResource(Res.string.codex_species_group_own)
    val srdGroup = stringResource(Res.string.codex_species_group_srd)
    val srd = srdNotAdded(species.map { it.name })
    return SpeciesSelectState(
        options =
            species.map { SelectOption(it.id, it.name, group = ownGroup) } +
                srd.map { (id, entry) ->
                    SelectOption(
                        id,
                        entry.name(language),
                        searchText = entry.names.all.joinToString(" "),
                        group = srdGroup,
                    )
                },
        selectedIds = setOfNotNull(selectedId),
        srd = srd.associate { (id, entry) -> id to SrdSuggestion(entry.name(language), entry.type) },
    )
}
