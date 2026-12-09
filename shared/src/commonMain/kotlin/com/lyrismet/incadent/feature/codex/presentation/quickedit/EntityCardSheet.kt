package com.lyrismet.incadent.feature.codex.presentation.quickedit

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.UndoToast
import com.lyrismet.incadent.core.designsystem.component.floatingBarAnchor
import com.lyrismet.incadent.feature.codex.domain.model.CreatureType
import com.lyrismet.incadent.feature.codex.domain.model.PartyClass
import com.lyrismet.incadent.feature.codex.presentation.form.ClassListSheet
import com.lyrismet.incadent.feature.codex.presentation.form.ClassSelectSheet
import com.lyrismet.incadent.feature.codex.presentation.form.CreatureTypeSelectSheet
import com.lyrismet.incadent.feature.codex.presentation.form.CreatureTypeSheetActions
import com.lyrismet.incadent.feature.codex.presentation.form.PlaceSelectSheet
import com.lyrismet.incadent.feature.codex.presentation.form.SpeciesSelectSheet
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySummaryItem
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySummarySheetActions
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySummarySheetContent

/** the entity card as a bottom sheet with the select sheets its quick edits open over it, every screen shows it so */
@Composable
fun EntityCardSheet(
    item: EntitySummaryItem,
    actions: EntitySummarySheetActions,
    quick: QuickEditState,
    onQuickEvent: (QuickEditUiEvent) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Box {
            EntitySummarySheetContent(item = item, actions = actions, onClose = onDismiss)
            UndoToast(
                action = quick.undoAction,
                onUndo = { onQuickEvent(QuickEditUiEvent.UndoClicked) },
                onFollowUp = { onQuickEvent(QuickEditUiEvent.UndoFollowUpClicked) },
                onDismiss = { onQuickEvent(QuickEditUiEvent.UndoDismissed) },
                modifier = floatingBarAnchor(),
            )
        }
    }
    // sheets of their own over the card, so dismissing one leaves the card open
    quick.placeSelect?.let { select ->
        PlaceSelectSheet(
            select = select,
            onChoose = { onQuickEvent(QuickEditUiEvent.PlacesChosen(it)) },
            onCreate = { name, checked -> onQuickEvent(QuickEditUiEvent.PlaceCreated(name, checked)) },
            onDismiss = { onQuickEvent(QuickEditUiEvent.EditCancelled) },
        )
    }
    quick.creatureTypeSelect?.let { select ->
        CreatureTypeSelectSheet(
            select = select,
            actions =
                CreatureTypeSheetActions(
                    onChoose = { onQuickEvent(QuickEditUiEvent.CreatureTypeChosen(it)) },
                    onCreate = { onQuickEvent(QuickEditUiEvent.CustomTypeCreated(it)) },
                    onRenamed = { id, name -> onQuickEvent(QuickEditUiEvent.CustomTypeRenamed(id, name)) },
                    onDelete = { onQuickEvent(QuickEditUiEvent.CustomTypeDeleted(it)) },
                    onDismiss = { onQuickEvent(QuickEditUiEvent.EditCancelled) },
                ),
        )
    }
    quick.classSelect?.let { select ->
        ClassSelectSheet(
            select = select,
            onChoose = { characterClass, subclass ->
                onQuickEvent(QuickEditUiEvent.ClassChosen(characterClass, subclass))
            },
            onDismiss = { onQuickEvent(QuickEditUiEvent.EditCancelled) },
        )
    }
    quick.classList?.let { PartyClassListSheet(it, onQuickEvent) }
    quick.speciesSelect?.let { select ->
        SpeciesSelectSheet(
            select = select,
            onChoose = { onQuickEvent(QuickEditUiEvent.LinkChosen(it.firstOrNull())) },
            onSrdChoose = { onQuickEvent(QuickEditUiEvent.SpeciesCreated(it.name, it.type)) },
            onCreate = { onQuickEvent(QuickEditUiEvent.SpeciesCreated(it, CreatureType.HUMANOID)) },
            onDismiss = { onQuickEvent(QuickEditUiEvent.EditCancelled) },
        )
    }
}

@Composable
private fun PartyClassListSheet(
    classes: List<PartyClass>,
    onQuickEvent: (QuickEditUiEvent) -> Unit,
) {
    ClassListSheet(
        classes = classes,
        onChange = { onQuickEvent(QuickEditUiEvent.ClassesChosen(it)) },
        onDismiss = { onQuickEvent(QuickEditUiEvent.EditCancelled) },
        withLevels = false,
    )
}
