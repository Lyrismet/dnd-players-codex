package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.combat.domain.damage.DamageTerm
import com.lyrismet.incadent.feature.combat.domain.damage.PlannedHit
import com.lyrismet.incadent.feature.combat.domain.damage.parseTerms
import com.lyrismet.incadent.feature.combat.domain.damage.planHit
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.model.HitEffect
import com.lyrismet.incadent.feature.combat.domain.round.isDown
import com.lyrismet.incadent.feature.combat.domain.round.isTracked
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun calcState(
    draft: CalcDraft,
    ctx: CalcContext,
    round: Int,
): CalcState {
    val damage = draft.mode == CalcMode.DAMAGE
    val actor = actorOf(draft, ctx)
    val targets = ctx.ordered.filter { it.id in draft.targets }.inTargetOrder(actor, draft.mode, ctx.ownIds)
    val terms = parseTerms(draft.expr.raw, draft.termTypes)
    val sum = terms.sumOf { it.amount }
    val rowMode = damage && (targets.size == 1 || draft.collapsed)
    val selected = selectedTargetId(draft, targets)
    val items = targets.map { calcTarget(it, draft, ctx, terms, selected == it.id) }
    return CalcState(
        mode = draft.mode,
        modes = calcModesFor(targets),
        overline = overline(draft, ctx, round, sourceName(draft.sourceId, ctx)),
        title = stringResource(titleOf(draft.mode)),
        sources = sourceChips(draft, ctx),
        done = draft.done,
        targetsHeader = targetsHeader(targets.size),
        reaction = if (damage) reactionOf(targets, ctx) else null,
        targets = items,
        offTargets = offTargetsOf(draft, ctx, actor),
        rowMode = rowMode,
        // the line of the hit on the chosen target is for damage only
        selectedTarget = if (damage && !rowMode) items.firstOrNull { it.selected } else null,
        typeHeader = typeHeader(draft),
        typeLabel = typeLabel(draft),
        types = DamageType.entries.map { TypeChip(it, it == currentType(draft)) },
        terms = termChips(draft),
        result = sum.toString(),
        preview = if (damage) emptyList() else previewLines(draft, targets, sum),
        keysShown = !(damage && draft.collapsed),
        canMore = damage && targets.isNotEmpty() && sum > 0,
        applyLabel = applyLabel(draft, targets.size, sum, healPart(draft, targets, ctx, sum)),
        applyEnabled = canApply(draft, targets, sum),
        toMax = if (draft.mode == CalcMode.HEAL) toMaxOf(targets) else null,
        setHeal = setHealOf(draft, targets, ctx, sum),
    )
}

/** a lone target is always the chosen one, among several it is the one pressed */
private fun selectedTargetId(
    draft: CalcDraft,
    targets: List<Combatant>,
): Long? =
    if (targets.size == 1) targets.first().id else draft.selectedTarget?.takeIf { id -> targets.any { it.id == id } }

/** temporary hit points need counted ones, so a guessed target takes damage and healing only */
internal fun calcModesFor(targets: List<Combatant>): List<CalcMode> {
    val counted = if (targets.all { it.isTracked() }) COUNTED_MODES else GUESSED_MODES
    return if (targets.size == 1) counted + CalcMode.SET else counted
}

private val GUESSED_MODES = listOf(CalcMode.DAMAGE, CalcMode.HEAL)
private val COUNTED_MODES = GUESSED_MODES + CalcMode.TEMP

private fun offTargetsOf(
    draft: CalcDraft,
    ctx: CalcContext,
    actor: Combatant?,
): List<OffTarget> =
    ctx.ordered
        .filter { it.id !in draft.targets && !it.isDown() && !it.dead }
        .inTargetOrder(actor, draft.mode, ctx.ownIds)
        .map { OffTarget(it.id, it.name) }

private fun canApply(
    draft: CalcDraft,
    targets: List<Combatant>,
    sum: Int,
): Boolean =
    when (draft.mode) {
        CalcMode.SET -> targets.size == 1 && draft.expr.raw.isNotEmpty()
        else ->
            targets.isNotEmpty() && sum > 0 && (draft.mode != CalcMode.TEMP || targets.all { it.isTracked() })
    }

private fun calcTarget(
    member: Combatant,
    draft: CalcDraft,
    ctx: CalcContext,
    terms: List<DamageTerm>,
    selected: Boolean,
): CalcTarget {
    val damage = draft.mode == CalcMode.DAMAGE
    val hit = planHit(terms, draft.scaleOf(member.id), ctx.resistances[member.id].orEmpty())
    return CalcTarget(
        id = member.id,
        name = member.name,
        side = member.rowSide(),
        half = member.id in draft.halves,
        shield = hit.terms.firstOrNull { it.effect != HitEffect.FULL }?.let { CalcShield(it.term.type, it.effect) },
        result = if (damage && terms.isNotEmpty()) hit.total.toString() else null,
        parts = if (damage) partsOf(hit) else emptyList(),
        selected = selected,
    )
}

private fun partsOf(hit: PlannedHit): List<CalcPart> =
    hit.terms.map { planned ->
        val raw = planned.term.amount
        val text = if (planned.effective == raw) raw.toString() else "$raw → ${planned.effective}"
        CalcPart(planned.term.type, planned.effect, text)
    }
