package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.runtime.MutableState
import com.lyrismet.incadent.feature.codex.domain.grouping.stateOf
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.combat.domain.damage.parseTerms
import com.lyrismet.incadent.feature.combat.domain.damage.planHit
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.round.ExactExpectation
import com.lyrismet.incadent.feature.combat.domain.round.Strike
import com.lyrismet.incadent.feature.combat.domain.round.isDown
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_calc_done_many
import incadent.shared.generated.resources.combat_calc_done_one
import incadent.shared.generated.resources.combat_calc_recorded_sub
import incadent.shared.generated.resources.combat_calc_recorded_title
import org.jetbrains.compose.resources.getString

/** what the calculator may use of the fight at the moment of an event */
@Suppress("LongParameterList")
internal class CalcSnapshot(
    val ordered: List<Combatant>,
    val moverId: Long?,
    val resistances: Map<Long, Map<DamageType, DamageState>>,
    // the words for a damage type and for what a hit proved about it, ready to put in a message
    val typeNames: Map<DamageType, String>,
    val stateTitles: Map<DamageState, String>,
    val expected: Map<Long, ExactExpectation> = emptyMap(),
)

internal class CalcHandler(
    private val editor: RoundEditor,
    private val calc: MutableState<CalcDraft?>,
    private val learner: VulnerabilityLearner,
) {
    fun onEvent(
        event: CalcEvent,
        snapshot: CalcSnapshot,
        chosenId: Long?,
    ) {
        val draft = calc.value
        when (event) {
            is CalcEvent.Opened -> calc.value = open(event.mode, snapshot, chosenId)
            CalcEvent.Closed -> calc.value = null
            else -> if (draft != null) onDraft(event, draft, snapshot)
        }
    }

    private fun open(
        mode: CalcMode,
        snapshot: CalcSnapshot,
        chosenId: Long?,
    ): CalcDraft {
        // a blow on yourself is rarer than one on somebody else, so the mover starts without a target
        val targets =
            if (mode == CalcMode.DAMAGE &&
                chosenId == snapshot.moverId
            ) {
                emptyList()
            } else {
                listOfNotNull(chosenId)
            }
        return CalcDraft(mode = mode, targets = targets, sourceId = snapshot.moverId)
    }

    private fun onDraft(
        event: CalcEvent,
        draft: CalcDraft,
        snapshot: CalcSnapshot,
    ) {
        when (event) {
            is CalcEvent.ModeSelected ->
                calc.value =
                    draft.copy(mode = event.mode, collapsed = false, selectedTarget = null)
            is CalcEvent.SourceSelected -> calc.value = draft.copy(sourceId = event.id)
            CalcEvent.CollapseToggled ->
                if (draft.mode ==
                    CalcMode.DAMAGE
                ) {
                    calc.value = draft.copy(collapsed = !draft.collapsed)
                }
            is CalcEvent.DefenseChosen -> chooseDefense(event, snapshot)
            is CalcEvent.ReactionToggled ->
                editor.withMember(
                    event.memberId,
                ) { _, m -> editor.actions.toggleReaction(m) }
            CalcEvent.MoreHit -> apply(draft, snapshot, more = true)
            CalcEvent.Applied -> apply(draft, snapshot, more = false)
            CalcEvent.HealedToMax -> healToMax(draft)
            is CalcEvent.SetHealChosen -> calc.value = draft.copy(asHeal = event.asHeal)
            else -> calc.value = CalcEditing.edit(draft, event)
        }
    }

    private fun apply(
        draft: CalcDraft,
        snapshot: CalcSnapshot,
        more: Boolean,
    ) {
        val terms = parseTerms(draft.expr.raw, draft.termTypes)
        val amount = terms.sumOf { it.amount }
        if (draft.mode == CalcMode.SET) {
            setExact(draft, snapshot, amount)
            return
        }
        if (draft.targets.isEmpty() || amount <= 0) return
        editor.edit { combat ->
            val targets = combat.targetsOf(draft)
            when (draft.mode) {
                CalcMode.DAMAGE -> {
                    val strikes =
                        targets.map {
                            Strike(
                                it,
                                planHit(
                                    terms,
                                    draft.scaleOf(it.id),
                                    snapshot.resistances[it.id].orEmpty(),
                                ),
                            )
                        }
                    editor.damage.damage(combat, draft.sourceId, strikes)
                    val dealt = strikes.sumOf { it.hit.total }
                    calc.value = if (more) nextHit(draft, targets, dealt) else null
                }
                CalcMode.HEAL -> editor.damage.heal(combat, draft.sourceId, targets, amount)
                CalcMode.TEMP -> editor.damage.giveTemp(combat, draft.sourceId, targets, amount)
                CalcMode.SET -> Unit
            }
            if (draft.mode != CalcMode.DAMAGE) calc.value = null
        }
    }

    private fun setExact(
        draft: CalcDraft,
        snapshot: CalcSnapshot,
        amount: Int,
    ) {
        val id = draft.targets.singleOrNull() ?: return
        val known = snapshot.expected[id]
        val heal = if (draft.asHeal && known != null) (amount - known.expected).coerceAtLeast(0) else 0
        editor.edit { combat ->
            val target = combat.combatants.firstOrNull { it.id == id } ?: return@edit
            editor.setExact(combat, draft.sourceId, target, amount, heal)
            calc.value = null
        }
    }

    private fun Combat.targetsOf(draft: CalcDraft): List<Combatant> =
        draft.targets.mapNotNull { id -> combatants.firstOrNull { it.id == id } }

    private fun healToMax(draft: CalcDraft) {
        if (draft.targets.isEmpty()) return
        editor.edit { combat ->
            val targets = combat.targetsOf(draft)
            editor.healToMax(combat, draft.sourceId, targets)
            calc.value = null
        }
    }

    /** the same calculator for the next blow: the sum is empty again and those who went down are no longer targets */
    private suspend fun nextHit(
        draft: CalcDraft,
        targets: List<Combatant>,
        dealt: Int,
    ): CalcDraft {
        val label =
            if (targets.size > 1) {
                getString(Res.string.combat_calc_done_many, draft.hit, targets.size)
            } else {
                getString(Res.string.combat_calc_done_one, draft.hit, targets.first().name)
            }
        val fresh = editor.fresh()?.combatants.orEmpty()
        val standing =
            draft.targets.filter { id ->
                fresh.firstOrNull { it.id == id }?.let { !it.isDown() && !it.dead } ==
                    true
            }
        return draft.copy(
            expr = draft.expr.clear(),
            termTypes = emptyList(),
            halves = emptySet(),
            selectedTarget = null,
            hit = draft.hit + 1,
            done = draft.done + DoneHit(label, dealt),
            targets = standing,
        )
    }

    /** the defense chosen on a part changes only that type, on the species when the target is one of a kind */
    private fun chooseDefense(
        event: CalcEvent.DefenseChosen,
        snapshot: CalcSnapshot,
    ) {
        val member = snapshot.ordered.firstOrNull { it.id == event.id } ?: return
        val known = snapshot.resistances[member.id].orEmpty().stateOf(event.type)
        if (known == event.state) return
        editor.edit {
            val note =
                UndoNote(
                    getString(
                        Res.string.combat_calc_recorded_title,
                        snapshot.stateTitles.getValue(event.state),
                        snapshot.typeNames.getValue(event.type),
                    ),
                    getString(Res.string.combat_calc_recorded_sub, member.name),
                )
            // an own entry of the type would hide what the species is told, so it goes and comes back on undo
            val own = learner.ownShields(member)
            val hiding = member.speciesId != null && event.type in own
            if (hiding) learner.writeOwn(member, own - event.type)
            learner.record(member, event.type, event.state, note) { if (hiding) learner.writeOwn(member, own) }
        }
    }
}
