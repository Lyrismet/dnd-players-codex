package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.runtime.MutableState
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.codex.domain.grouping.FactDraft
import com.lyrismet.incadent.feature.codex.domain.grouping.undoFactChange
import com.lyrismet.incadent.feature.codex.domain.grouping.withFact
import com.lyrismet.incadent.feature.codex.domain.repository.NpcRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.entityWriteLock
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_features_added
import incadent.shared.generated.resources.combat_features_changed
import incadent.shared.generated.resources.combat_features_undo
import incadent.shared.generated.resources.features_removed_title
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.getString

/** the sheet of the features of the chosen participant: the facts written to its record, or to the fight without one */
internal class FeaturesHandler(
    private val editor: RoundEditor,
    private val selected: MutableState<Long?>,
    private val draft: MutableState<FeaturesDraft?>,
    private val npcRepository: NpcRepository,
    private val own: OwnFeatures,
    private val undo: UndoController,
) {
    fun onEvent(event: CombatRoundEvent.FeaturesEvent) {
        val current = draft.value
        when (event) {
            is CombatRoundEvent.FeaturesOpened ->
                selected.value?.let {
                    draft.value = FeaturesDraft(it, FactDraft(event.fact.orEmpty(), event.fact))
                }
            is CombatRoundEvent.FactDraftChanged -> draft.value = current?.copy(fact = event.draft)
            CombatRoundEvent.FeaturesClosed -> draft.value = null
            CombatRoundEvent.FactSaved -> current?.let { save(it) }
            is CombatRoundEvent.FactRemoved -> current?.let { write(it.memberId, event.fact, null) }
            is CombatRoundEvent.ShieldTapped,
            CombatRoundEvent.ShieldsEditStarted,
            CombatRoundEvent.ShieldsEditDone,
            -> Unit
        }
    }

    private fun save(d: FeaturesDraft) {
        if (d.fact.text.isBlank()) return
        draft.value = d.copy(fact = FactDraft())
        write(d.memberId, d.fact.editing, d.fact.text)
    }

    /** takes [removed] out of the facts and puts [added] in its place, a fact written to a record can be taken back */
    private fun write(
        memberId: Long,
        removed: String?,
        added: String?,
    ) = editor.withMember(memberId) { _, member ->
        val before = own.facts(member)
        val after = if (added == null) before.filterNot { it == removed } else before.withFact(added, removed)
        if (after == before) return@withMember
        own.writeFacts(member, after)
        val npcId = member.npcId
        if (removed != null) {
            tellTaken(member.id, removed, before, after)
        } else if (npcId != null) {
            tellAdded(npcId, npcRepository.getById(npcId)?.name ?: member.name, before, after)
        }
    }

    private suspend fun tellTaken(
        memberId: Long,
        fact: String,
        before: List<String>,
        after: List<String>,
    ) {
        val putBack: suspend () -> Unit = {
            editor.withMember(memberId) { _, member ->
                own.writeFacts(member, own.facts(member).undoFactChange(before, after))
            }
        }
        if (after.size == before.size) {
            undo.showMade(getString(Res.string.combat_features_changed), fact, null, putBack)
        } else {
            undo.show(getString(Res.string.features_removed_title), fact, onUndo = putBack)
        }
    }

    private suspend fun tellAdded(
        npcId: Long,
        name: String,
        before: List<String>,
        after: List<String>,
    ) = undo.show(getString(Res.string.combat_features_added, name), getString(Res.string.combat_features_undo)) {
        val added = after.filterNot { it in before }
        entityWriteLock.withLock {
            npcRepository.getById(npcId)?.let {
                npcRepository.upsert(
                    it.copy(
                        facts =
                            it.facts.filterNot { f ->
                                f in
                                    added
                            },
                    ),
                )
            }
        }
    }
}
