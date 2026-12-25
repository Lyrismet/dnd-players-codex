package com.lyrismet.incadent.feature.me.presentation

import com.lyrismet.incadent.core.undo.UndoAction
import com.lyrismet.incadent.feature.codex.domain.grouping.decodeFacts
import com.lyrismet.incadent.feature.codex.domain.model.Ability
import com.lyrismet.incadent.feature.codex.domain.model.CharacterFeat
import com.lyrismet.incadent.feature.codex.domain.model.CharacterResource
import com.lyrismet.incadent.feature.codex.domain.model.CharacterSheet
import com.lyrismet.incadent.feature.codex.domain.model.CharacterSpell
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.codex.domain.model.FifthEditionRules
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.Skill
import com.lyrismet.incadent.feature.codex.presentation.summary.NpcVulnerabilities
import com.lyrismet.incadent.feature.me.domain.AbilityStrip
import com.lyrismet.incadent.feature.me.domain.canLevelUp
import com.lyrismet.incadent.feature.me.domain.featureResources
import com.lyrismet.incadent.feature.me.domain.headerNumbers
import com.lyrismet.incadent.feature.me.domain.slotColumns
import com.lyrismet.incadent.feature.me.domain.spellLevels
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsBlockState
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsUiState

/** the numbers of the header and the breakdowns shown in the popovers, from the stored sheet alone */
internal class MeSheetFigures(
    sheet: CharacterSheet,
    vitals: CharacterVitals,
    level: Int,
) {
    val numbers = headerNumbers(sheet, vitals.armorClass, level)
    val breakdown = breakdown(sheet, level)
}

/** puts the stored records and the remembered screen state together into what the screen draws */
@Suppress("LongParameterList")
internal fun buildMeCharacter(
    member: PartyMember,
    vitals: CharacterVitals,
    sheet: CharacterSheet,
    figures: MeSheetFigures,
    strips: List<AbilityStrip>,
    resources: List<CharacterResource>,
    spells: List<CharacterSpell>,
    feats: List<CharacterFeat>,
    tabs: List<MeTab>,
    ui: MeUiState,
    readOnly: Boolean,
    items: MeItems,
    liveSessionTitle: String?,
    holdTip: Boolean,
    undo: UndoAction?,
): MeCharacter =
    MeCharacter(
        id = member.id,
        name = member.name,
        canLevelUp = member.canLevelUp,
        portrait = member.portrait,
        characterClass = member.characterClass,
        subclass = member.subclass,
        level = member.level,
        classes = member.classes,
        race = member.race,
        fallen = member.fallen,
        vitals = vitals,
        numbers = figures.numbers,
        tab = ui.tab.takeIf { it in tabs } ?: MeTab.SHEET,
        tabs = tabs,
        spellsHidden = sheet.spellsHidden,
        sheet = sheetState(sheet, member, strips, feats, ui),
        spells = spellsState(sheet, member.level ?: 1, resources, spells, ui.spells, readOnly, holdTip, undo),
        resources = featureResources(resources),
        breakdown = figures.breakdown,
        popover = ui.popover,
        initiativeRoll = ui.initiativeRoll,
        // one sheet at a time, the first open one in this order wins
        overlay =
            ui.overlay(vitals)
                ?: ui.rest?.overlay(vitals, resources, liveSessionTitle)
                ?: ui.wallet?.let { MeOverlay.Wallet(it, it.change(sheet.purse)) },
        items = items,
        liveSessionTitle = liveSessionTitle,
        menuOpen = ui.menuOpen,
        readOnly = readOnly,
        photoCrop = ui.photoCrop,
    )

internal fun meTabs(hasSpells: Boolean): List<MeTab> =
    buildList {
        add(MeTab.SHEET)
        if (hasSpells) add(MeTab.SPELLS)
        add(MeTab.RESOURCES)
        add(MeTab.ITEMS)
    }

@Suppress("LongParameterList")
private fun spellsState(
    sheet: CharacterSheet,
    level: Int,
    resources: List<CharacterResource>,
    spells: List<CharacterSpell>,
    ui: SpellsUiState,
    readOnly: Boolean,
    holdTip: Boolean,
    undo: UndoAction?,
): SpellsBlockState {
    val columns = slotColumns(resources)
    val levels = spellLevels(columns)
    return SpellsBlockState(
        ability = sheet.spellAbility,
        saveDc = FifthEditionRules.spellSaveDc(sheet, level),
        attack = FifthEditionRules.spellAttack(sheet, level),
        characterLevel = level,
        columns = columns,
        spells = spells,
        // a level whose slots and spells are gone has nothing to open
        openLevel = ui.openLevel?.takeIf { it in levels },
        card = spells.firstOrNull { it.id == ui.cardId },
        draft = ui.draft,
        readOnly = readOnly,
        holdTip = holdTip,
        undo = undo,
        block = ui.block,
        descriptionDraft = ui.descriptionDraft,
        tilesEditable = true,
        importSheet = ui.importSheet,
        importHint = ui.importHint,
    )
}

private fun sheetState(
    sheet: CharacterSheet,
    member: PartyMember,
    strips: List<AbilityStrip>,
    feats: List<CharacterFeat>,
    ui: MeUiState,
): MeSheetState =
    MeSheetState(
        source = sheet,
        filled = sheet.abilities.isNotEmpty(),
        strips = strips,
        searchOpen = ui.searchOpen,
        query = ui.query,
        inspiration = sheet.inspiration,
        languages = ui.textDrafts[MeText.LANGUAGES] ?: sheet.languages,
        background = sheet.background,
        alignment = sheet.alignment,
        personality = ui.textDrafts[MeText.PERSONALITY] ?: sheet.personality,
        shields =
            NpcVulnerabilities(
                own = member.vulnerabilities,
                facts = decodeFacts(sheet.features),
                name = member.name,
            ),
        feats = feats,
        featDraft = ui.featDraft,
    )

private fun breakdown(
    sheet: CharacterSheet,
    level: Int,
): MeBreakdown =
    MeBreakdown(
        level = level,
        dexterityBonus = FifthEditionRules.abilityBonus(sheet, Ability.DEXTERITY),
        wisdomBonus = FifthEditionRules.abilityBonus(sheet, Ability.WISDOM),
        perceptionProficiency = sheet.mark(Skill.PERCEPTION),
        initiativeAdjustment = sheet.initiativeAdjustment,
        passiveAdjustment = sheet.passivePerceptionAdjustment,
    )
