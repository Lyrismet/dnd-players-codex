package com.lyrismet.incadent.feature.me.presentation.vitals

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.core.format.joinWithDot
import com.lyrismet.incadent.feature.codex.domain.grouping.classLine
import com.lyrismet.incadent.feature.codex.domain.grouping.classesLine
import com.lyrismet.incadent.feature.codex.domain.model.PartyClass
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.campaign_player_level_format
import incadent.shared.generated.resources.class_level_template
import org.jetbrains.compose.resources.stringResource

/** "тифлинг · колдунья 7 ур." under the name of the character, several classes carry their own levels */
@Composable
fun characterLine(
    race: String,
    characterClass: String,
    subclass: String,
    level: Int?,
    classes: List<PartyClass>,
): String {
    if (classes.size >= 2) {
        return joinWithDot(race, classes.classesLine(stringResource(Res.string.class_level_template)))
    }
    val levelText = level?.let { stringResource(Res.string.campaign_player_level_format, it) }
    return joinWithDot(race, classLine(characterClass, subclass), levelText.orEmpty())
}
