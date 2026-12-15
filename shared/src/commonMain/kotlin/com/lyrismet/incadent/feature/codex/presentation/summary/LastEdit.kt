package com.lyrismet.incadent.feature.codex.presentation.summary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.format.EMPTY_VALUE_DASH
import com.lyrismet.incadent.core.format.toDisplayDate
import com.lyrismet.incadent.core.localization.currentAppLanguage
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.campaign.presentation.sheet.LocalRoomPeople
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.model.QuestStatus
import com.lyrismet.incadent.feature.codex.domain.model.RecordEdit
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.codex_edit_by_format
import incadent.shared.generated.resources.codex_edit_revert
import incadent.shared.generated.resources.codex_edit_sheet_title
import incadent.shared.generated.resources.codex_edit_was
import incadent.shared.generated.resources.codex_quest_reward_label
import incadent.shared.generated.resources.entity_sheet_life_label
import incadent.shared.generated.resources.entity_sheet_nicknames_label
import incadent.shared.generated.resources.entity_sheet_npc_race_label
import incadent.shared.generated.resources.entity_sheet_party_class_label
import incadent.shared.generated.resources.entity_sheet_party_hp_label
import incadent.shared.generated.resources.entity_sheet_party_level_label
import incadent.shared.generated.resources.entity_sheet_party_player_label
import incadent.shared.generated.resources.entity_sheet_party_presence_label
import incadent.shared.generated.resources.entity_sheet_relation_label
import incadent.shared.generated.resources.entity_sheet_species_hp_label
import incadent.shared.generated.resources.entity_sheet_status_label
import incadent.shared.generated.resources.quick_edit_label_description
import incadent.shared.generated.resources.quick_edit_label_name
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** the last change of every record that another account made, read once at the root */
val LocalRecordEdits = staticCompositionLocalOf<Map<Pair<EntityKind, Long>, RecordEdit>> { emptyMap() }

internal fun EntityRef.kind(): EntityKind =
    when (this) {
        is EntityRef.Npc -> EntityKind.NPC
        is EntityRef.Location -> EntityKind.LOCATION
        is EntityRef.Quest -> EntityKind.QUEST
        is EntityRef.Party -> EntityKind.PARTY
        is EntityRef.Species -> EntityKind.SPECIES
        is EntityRef.Item -> EntityKind.ITEM
    }

/** "правка: Имя, дата" under the card's header, only when another player changed the record last */
@OptIn(ExperimentalTime::class)
@Composable
internal fun LastEditLine(
    ref: EntityRef,
    onRevert: ((EntityRef) -> Unit)?,
) {
    val people = LocalRoomPeople.current
    val edit = LocalRecordEdits.current[ref.kind() to ref.id]
    if (edit == null || people == null || edit.editedBy == people.myUid) return
    val name = people.nameOf(edit.editedBy)
    if (name.isEmpty()) return
    var open by remember(ref) { mutableStateOf(false) }
    val date =
        edit.editedAt
            ?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.currentSystemDefault()) }
            ?.toDisplayDate(currentAppLanguage())
            .orEmpty()
    val line = stringResource(Res.string.codex_edit_by_format, name, date).trimEnd(',', ' ')
    Text(
        line,
        fontSize = AppFontSize.Small,
        color = AppPalette.TextSecondary,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier.clickable { open = true },
    )
    if (open) {
        LastEditSheet(ref, edit, line, onDismiss = { open = false }, onRevert = onRevert)
    }
}

@Composable
private fun LastEditSheet(
    ref: EntityRef,
    edit: RecordEdit,
    title: String,
    onDismiss: () -> Unit,
    onRevert: ((EntityRef) -> Unit)?,
) {
    val rows = editRows(ref.kind(), edit)
    AppBottomSheet(onDismissRequest = onDismiss) {
        AppSheetColumn(spacing = 14.dp, scroll = true, header = {
            AppSheetHeader(
                title = title,
                onClose = onDismiss,
                overline = stringResource(Res.string.codex_edit_sheet_title),
                overlineColor = AppPalette.TextSecondary,
                closeSize = 32.dp,
            )
        }) {
            rows.forEach { (label, was) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionOverline(label)
                    Text(
                        stringResource(Res.string.codex_edit_was, was),
                        style =
                            MaterialTheme.typography.bodyMedium.copy(
                                fontSize = AppFontSize.Medium,
                                lineHeight = 22.sp,
                            ),
                        color = AppPalette.TextPrimary,
                    )
                }
            }
            if (onRevert != null) {
                AppButton(
                    text = stringResource(Res.string.codex_edit_revert),
                    onClick = {
                        onDismiss()
                        onRevert(ref)
                    },
                    size = ButtonSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** the changed fields the card shows with the text each held before, a column the card does not name is left out */
@Composable
private fun editRows(
    kind: EntityKind,
    edit: RecordEdit,
): List<Pair<String, String>> {
    val npcStatus = npcStatusLabels()
    val life = npcLifeLabels()
    val presence = partyPresenceLabels()
    val quest = questStatusLabels()
    val labels = fieldLabels(kind)
    return edit.previous.mapNotNull { (column, value) ->
        val label = labels[column] ?: return@mapNotNull null
        val shown =
            when (column) {
                "status" -> statusText(kind, value, npcStatus, quest)
                "life_state" -> NpcLifeState.entries.firstOrNull { it.name == value }?.let(life::get)
                "presence" -> PartyPresence.entries.firstOrNull { it.name == value }?.let(presence::get)
                else -> value
            }
        label to shown.orEmpty().ifBlank { EMPTY_VALUE_DASH }
    }
}

private fun statusText(
    kind: EntityKind,
    raw: String?,
    npc: Map<NpcStatus, String>,
    quest: Map<QuestStatus, String>,
): String? =
    when (kind) {
        EntityKind.QUEST -> QuestStatus.entries.firstOrNull { it.name == raw }?.let(quest::get)
        else -> NpcStatus.entries.firstOrNull { it.name == raw }?.let(npc::get)
    }

@Composable
private fun fieldLabels(kind: EntityKind): Map<String, String> =
    buildMap {
        put("name", stringResource(Res.string.quick_edit_label_name))
        put("title", stringResource(Res.string.quick_edit_label_name))
        put("description", stringResource(Res.string.quick_edit_label_description))
        put("notes", stringResource(Res.string.quick_edit_label_description))
        put("nicknames", stringResource(Res.string.entity_sheet_nicknames_label))
        put("race", stringResource(Res.string.entity_sheet_npc_race_label))
        put("character_class", stringResource(Res.string.entity_sheet_party_class_label))
        put("player_name", stringResource(Res.string.entity_sheet_party_player_label))
        put("reward", stringResource(Res.string.codex_quest_reward_label))
        put("level", stringResource(Res.string.entity_sheet_party_level_label))
        put("hp_max", stringResource(Res.string.entity_sheet_party_hp_label))
        put("hit_points", stringResource(Res.string.entity_sheet_species_hp_label))
        put("life_state", stringResource(Res.string.entity_sheet_life_label))
        put("presence", stringResource(Res.string.entity_sheet_party_presence_label))
        put(
            "status",
            stringResource(
                if (kind ==
                    EntityKind.QUEST
                ) {
                    Res.string.entity_sheet_status_label
                } else {
                    Res.string.entity_sheet_relation_label
                },
            ),
        )
    }
