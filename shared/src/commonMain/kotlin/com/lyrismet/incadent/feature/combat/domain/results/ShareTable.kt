package com.lyrismet.incadent.feature.combat.domain.results

import com.lyrismet.incadent.feature.combat.domain.grouping.baseName
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.CombatEventKind
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.model.Combatant

private const val MAX_FULL_ROWS = 8

/** a line of the table on the picture of a fight, same enemies of a big fight share one */
data class ShareRow(
    val name: String,
    val subtitle: String,
    val side: CombatSide,
    val dealt: Int,
    val taken: Int,
    val healed: Int,
    val defeated: Boolean,
)

/** [compact] is a big fight, its rows are one line high and carry no subtitle */
data class ShareTable(
    val rows: List<ShareRow>,
    val compact: Boolean,
)

/** the results of the fight as the picture shows them, [subtitleOf] is the line under a participant's name */
fun shareTable(
    combat: Combat,
    subtitleOf: (Combatant) -> String,
): ShareTable {
    val compact = combat.combatants.size > MAX_FULL_ROWS
    val members = combat.combatants.associateBy { it.id }
    val heals = combat.events.filter { it.kind == CombatEventKind.HEAL }
    val rows =
        resultRows(combat).map { row ->
            ShareRow(
                name = row.name,
                subtitle = if (compact) "" else subtitleOf(members.getValue(row.memberId)),
                side = row.side,
                dealt = row.dealt,
                taken = row.taken,
                healed = heals.filter { it.sourceId == row.memberId }.sumOf { it.amount },
                defeated = row.side == CombatSide.ENEMY && row.result is ParticipantResult.Down,
            )
        }
    return ShareTable(if (compact) rows.foldEnemies() else rows, compact)
}

/** "Пират I" and "Пират II" as one "Пират ×2" with their numbers added up, struck out once all of them are down */
private fun List<ShareRow>.foldEnemies(): List<ShareRow> {
    val (enemies, others) = partition { it.side == CombatSide.ENEMY }
    return others +
        enemies.groupBy { it.name.baseName() }.map { (name, same) ->
            same.singleOrNull() ?: same.first().copy(
                name = "$name ×${same.size}",
                dealt = same.sumOf { it.dealt },
                taken = same.sumOf { it.taken },
                healed = same.sumOf { it.healed },
                defeated = same.all { it.defeated },
            )
        }
}
