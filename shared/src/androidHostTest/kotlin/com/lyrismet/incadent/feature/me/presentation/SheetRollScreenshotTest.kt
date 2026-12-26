package com.lyrismet.incadent.feature.me.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.dice.DiceRoll
import com.lyrismet.incadent.core.dice.d20Check
import com.lyrismet.incadent.feature.codex.domain.model.Ability
import com.lyrismet.incadent.feature.codex.domain.model.CharacterSheet
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.codex.domain.model.CoinPurse
import com.lyrismet.incadent.feature.codex.domain.model.Proficiency
import com.lyrismet.incadent.feature.codex.domain.model.Skill
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsBlockState
import com.lyrismet.incadent.feature.mention.presentation.MentionField
import com.lyrismet.incadent.feature.mention.presentation.MentionLookups
import com.lyrismet.incadent.feature.mention.presentation.MentionSource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.time.Instant

private fun thrown(
    value: Int,
    bonus: Int,
) = DiceRoll(d20Check(bonus), listOf(value), Instant.fromEpochMilliseconds(0))

private val Sheet =
    CharacterSheet(
        abilities = mapOf(Ability.STRENGTH to 16, Ability.DEXTERITY to 14),
        skillMarks = mapOf(Skill.ATHLETICS to Proficiency.PROFICIENT),
    )

private val Athletics = MeOverlay.SkillEdit(Skill.ATHLETICS, 1, Sheet)

// the sheet bodies and the initiative card, a bottom sheet itself opens in its own window the capture does not see
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class SheetRollScreenshotTest {
    @Test
    fun `a skill offers the throw with its bonus`() {
        capture("skill_roll") { SkillSheetBody(Athletics) {} }
    }

    @Test
    fun `a skill after the throw`() {
        capture("skill_rolled") { SkillSheetBody(Athletics.copy(roll = thrown(12, 5))) {} }
    }

    @Test
    fun `a changed adjustment brings the button back`() {
        val changed = Athletics.copy(sheet = Sheet.copy(skillAdjustments = mapOf(Skill.ATHLETICS to 1)))
        capture("skill_roll_changed") { SkillSheetBody(changed.copy(roll = thrown(12, 5))) {} }
    }

    @Test
    fun `a saving throw after the throw`() {
        capture("save_rolled") { SaveSheetBody(MeOverlay.Save(Ability.STRENGTH, 5, thrown(12, 5))) {} }
    }

    @Test
    fun `a saving throw of an empty sheet is a plain d20`() {
        capture("save_roll_plain") { SaveSheetBody(MeOverlay.Save(Ability.STRENGTH, null)) {} }
    }

    @Test
    fun `the initiative card offers the throw`() {
        capture("initiative_roll") { Tiles(roll = null) }
    }

    @Test
    fun `the initiative card after the throw`() {
        capture("initiative_rolled") { Tiles(roll = thrown(9, 2)) }
    }

    @Test
    fun `the initiative card of an archived campaign only explains the number`() {
        capture("initiative_archived") { Tiles(roll = null, readOnly = true) }
    }

    private fun capture(
        name: String,
        content: @Composable () -> Unit,
    ) {
        captureRoboImage("me/$name.png") {
            AppTheme { Box(Modifier.background(AppPalette.Surface)) { content() } }
        }
    }

    @Composable
    private fun Tiles(
        roll: DiceRoll?,
        readOnly: Boolean = false,
    ) {
        Box(Modifier.padding(16.dp)) { MeTiles(character(roll, readOnly)) {} }
    }

    private fun character(
        roll: DiceRoll?,
        readOnly: Boolean,
    ): MeCharacter {
        val vitals = CharacterVitals(hpMax = 30, hpCurrent = 25, armorClass = 15)
        val figures = MeSheetFigures(Sheet, vitals, level = 1)
        val mention = MentionSource(emptyList(), MentionLookups(emptyMap(), emptyMap())) { _, _ -> error("unused") }
        return MeCharacter(
            id = 1,
            name = "Aria",
            canLevelUp = true,
            portrait = null,
            characterClass = "",
            subclass = "",
            level = 1,
            race = "",
            fallen = false,
            vitals = vitals,
            numbers = figures.numbers,
            tab = MeTab.SHEET,
            tabs = meTabs(hasSpells = false),
            spellsHidden = true,
            sheet = MeSheetState(Sheet, true, emptyList(), false, "", false, "", "", "", ""),
            spells =
                SpellsBlockState(
                    null,
                    null,
                    null,
                    1,
                    emptyList(),
                    emptyList(),
                    null,
                    null,
                    null,
                    false,
                    tilesEditable = true,
                ),
            resources = emptyList(),
            breakdown = figures.breakdown,
            popover = MeTile.INITIATIVE,
            initiativeRoll = roll,
            overlay = null,
            items = MeItems(emptyList(), CoinPurse(), "", null, MentionField(mention, null)),
            liveSessionTitle = null,
            menuOpen = false,
            readOnly = readOnly,
        )
    }
}
