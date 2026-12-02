package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.feature.combat.domain.forecast.HitForecast
import com.lyrismet.incadent.feature.combat.domain.forecast.HitScaleWords
import com.lyrismet.incadent.feature.combat.domain.forecast.SpeciesHitObservation
import com.lyrismet.incadent.feature.combat.domain.forecast.ledgerOf
import com.lyrismet.incadent.feature.combat.domain.forecast.permilleOf
import com.lyrismet.incadent.feature.combat.domain.forecast.permilleOfExact
import com.lyrismet.incadent.feature.combat.domain.forecast.stateAtPermille
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.CombatEventKind
import com.lyrismet.incadent.feature.combat.domain.model.CombatState
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.round.forecast
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.hp_exact_value
import incadent.shared.generated.resources.hp_scale_estimate_approx
import incadent.shared.generated.resources.hp_scale_estimate_at_least
import incadent.shared.generated.resources.hp_scale_estimate_exact
import incadent.shared.generated.resources.hp_scale_estimate_exact_max
import incadent.shared.generated.resources.hp_scale_estimate_range
import incadent.shared.generated.resources.hp_scale_estimate_unknown
import org.jetbrains.compose.resources.stringResource

private const val FULL = 1000

/** the scale under "how many are left", where the thumb stands, the estimate with its source and what was typed */
@Composable
internal fun panelScale(
    combat: Combat,
    member: Combatant,
    seen: List<SpeciesHitObservation>,
): PanelScale {
    val forecast = combat.forecast(member, seen)
    val thumb = scaleThumb(combat, member, forecast)
    val near = thumb?.let { place -> stateAtPermille(place) }
    val words =
        HitScaleWords.map { (state, permille) ->
            ScaleWord(stringResource(state.shortLabel()), permille, near = state == near)
        }
    return PanelScale(
        thumb = thumb,
        words = words,
        exact = (forecast as? HitForecast.Exact)?.let { stringResource(Res.string.hp_exact_value, it.remaining) },
    )
}

/** how full the bars of a row are, where the slider stands, or the place of the word when it was never moved */
internal fun scaleFill(
    combat: Combat,
    member: Combatant,
    forecast: HitForecast,
): Float = ((scaleThumb(combat, member, forecast) ?: permilleOf(member.state) ?: 0) / FULL.toFloat()).coerceIn(0f, 1f)

private fun scaleThumb(
    combat: Combat,
    member: Combatant,
    forecast: HitForecast,
): Int? {
    if (forecast is HitForecast.Exact) return permilleOfExact(forecast.remaining, combat.ledgerOf(member.id).net)
    val last =
        combat.events.lastOrNull {
            it.targetId == member.id &&
                it.kind == CombatEventKind.STATE &&
                it.state != null
        }
    return when {
        last != null && last.raw > 0 && last.state == member.state -> last.raw
        last == null && member.state == CombatState.WHOLE -> null
        else -> permilleOf(member.state) ?: last?.state?.let { permilleOf(it) }
    }?.coerceIn(0, FULL)
}

@Composable
internal fun estimateText(forecast: HitForecast): String =
    when (forecast) {
        is HitForecast.Exact ->
            forecast.max?.let { stringResource(Res.string.hp_scale_estimate_exact_max, forecast.remaining, it) }
                ?: stringResource(Res.string.hp_scale_estimate_exact, forecast.remaining)
        is HitForecast.Estimate ->
            forecast.remainingRange?.let { stringResource(Res.string.hp_scale_estimate_range, it.first, it.last) }
                ?: stringResource(Res.string.hp_scale_estimate_approx, forecast.remaining)
        is HitForecast.AtLeast -> stringResource(Res.string.hp_scale_estimate_at_least, forecast.damage + 1)
        HitForecast.Unknown -> stringResource(Res.string.hp_scale_estimate_unknown)
    }
