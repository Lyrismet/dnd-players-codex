package com.lyrismet.incadent.feature.codex.presentation.quickedit

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.core.undo.UndoController
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.place_move_from
import incadent.shared.generated.resources.place_move_here
import incadent.shared.generated.resources.quick_edit_changed_suffix
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.stringResource

/** offers the committed changes worth an undo to the undo bar, a place move is titled by the move itself */
@Composable
fun rememberEntityChangeReporter(undoController: UndoController): suspend (EntityChange) -> Unit {
    val fieldTitles = rememberQuickEditFieldTitles()
    val changedSuffix = stringResource(Res.string.quick_edit_changed_suffix)
    return { change ->
        if (change.field.offersUndo) {
            val title = fieldTitles.getValue(change.field)
            val shown =
                if (change.field == QuickEditField.MOVE ||
                    change.field == QuickEditField.REVERT
                ) {
                    title
                } else {
                    title + changedSuffix
                }
            undoController.show(shown, change.subtitle(), onUndo = change.restore)
        }
    }
}

// the places a change moved are told as a sentence, any other change is told by the name of its record
private suspend fun EntityChange.subtitle(): String {
    val places = moved?.takeIf { it.count > 0 } ?: return entityName
    return if (places.fromName != null) {
        getPluralString(Res.plurals.place_move_from, places.count, places.count, places.fromName)
    } else {
        getPluralString(Res.plurals.place_move_here, places.count, places.count)
    }
}
