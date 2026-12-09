package com.lyrismet.incadent.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** raw palette from the v5 design mock - feature code goes through the status mappers instead of these values */
object AppPalette {
    // фон / поверхности
    val Background = Color(0xFF121318)
    val NavBar = Color(0xFF0F1015)
    val Surface = Color(0xFF1A1B23)
    val SurfaceElevated = Color(0xFF2A2C37)
    val SurfaceVariant = Color(0xFF17181F)
    val SurfaceInput = Color(0xFF1E1F28)
    val SurfaceFooter = Color(0xFF16171E)
    val SurfacePopover = Color(0xFF22242E)
    val Border = Color(0xFF2C2F3A)
    val BorderSubtle = Color(0xFF262833)
    val BorderHover = Color(0xFF3A3D4B)
    val BorderPopover = Color(0xFF343746)

    // unselected radio ring of the settings option rows - the mockup's #4A4D5C
    val RadioIdle = Color(0xFF4A4D5C)

    // текст
    val TextPrimary = Color(0xFFE2E8F0)
    val TextDescription = Color(0xFFC9D0DC)
    val TextHeading = Color(0xFFF1EBDD)
    val TextSecondary = Color(0xFF8A93A6)
    val TextTertiary = Color(0xFF6B7385)
    val TextMuted = Color(0xFFA7B0C0)

    // акценты
    // gold that means a state (hit points, wounded, party, active quest, effect), it ignores the accent
    val StateGold = Color(0xFFD4AF37)
    val StateGoldBright = Color(0xFFE2C044)

    // the accent the player picked, gold unless changed in Settings
    val Gold: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppAccent.current.main
    val GoldBright: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppAccent.current.bright
    val GoldDim: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppAccent.current.dim
    val Maroon = Color(0xFF9B2C2C)
    val MaroonBright = Color(0xFFF08A8A)
    val MaroonHover = Color(0xFFB23434)
    val Emerald = Color(0xFF3FA97C)
    val EmeraldBright = Color(0xFF6FCF97)
    val Parchment = Color(0xFFD8C9A3)
    val Azure = Color(0xFF8CB8EC)

    // warm accent of the v9 design (a copy from another player, rest, a warning) and the entity greys
    val Warm = Color(0xFFE9A27A)

    // a wounded character and the conditions on it in the simple fight
    val Wound = Color(0xFFE8A15A)

    // the crossed swords of a detailed fight
    val Blade = Color(0xFFC9A0A0)
    val EntityNeutral = Color(0xFFB4BAC6)
    val EntityDead = Color(0xFF8E939C)

    // мёртв
    val DeadBackground = Color(0xFF07080A)

    // стороны и состояния боя
    val Enemy = Color(0xFFC0443F)
    val Party = Color(0xFF6EA0E6)
    val PartyRowBorder = Color(0x736EA0E6)
    val Slate = Color(0xFF94A3B8)
    val SlateTint = Color(0x1F94A3B8)
    val Bloodied = Color(0xFFE0794A)
    val Barely = Color(0xFFE5484D)
    val Amber = Color(0xFFF0B43C)
    val AmberOutline = Color(0x8CF0B43C)

    // сопротивление, иммунитет и уязвимость в тексте
    val ResistanceText = Color(0xFFF6CC72)
    val ImmunityText = Color(0xFFF1F3F7)
    val VulnerabilityText = Color(0xFFF59A93)

    // группы состояний: стеснение и ослабление
    val RestraintChip = Color(0xFFF2B8B8)
    val RestraintOn = Color(0xFFF6CACA)
    val WeakeningChip = Color(0xFFCDB6F2)
    val WeakeningTitle = Color(0xFFBFA3EE)
    val WeakeningOn = Color(0xFFDCCBF7)
    val WeakeningTint = Color(0x33966EDC)

    // the magic colour the player picked, arcane violet unless changed in Settings
    val Arcane: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppMagic.current.main
    val ArcaneLight: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppMagic.current.light
    val ArcaneCell: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppMagic.current.cell
    val ArcaneCellOff: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppMagic.current.cellOff
    val ArcaneCellBorder: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppMagic.current.cellBorder
    val GoldCellOff: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppAccent.current.cellOff
    val GoldCellBorder: Color
        @Composable @ReadOnlyComposable
        get() = LocalAppAccent.current.cellBorder

    val WeakeningOnFill = Color(0x3D966EDC)
    val WeakeningOnBorder = Color(0xB3966EDC)

    // тёмные заливки кнопок и строк боя
    val RowDivider = Color(0xFF1F2029)
    val BadgeFill = Color(0xFF23252F)
    val HealOnFill = Color(0xFF0E1A14)
    val TempOnFill = Color(0xFF10151D)

    // оверлеи и эффекты
    val Scrim = Color(0xFF050508)
    val FlameHot = Color(0xFFFFF3B0)
    val FlameAmber = Color(0xFFFFB347)
    val FlameOrange = Color(0xFFFF6A3D)
    val FlameEmber = Color(0xFFE4572E)
}
