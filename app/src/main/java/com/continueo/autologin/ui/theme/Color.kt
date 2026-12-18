package com.continueo.autologin.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Default Blue
val PrimaryBlue = Color(0xFF1A3A6B)
val SecondaryBlue = Color(0xFF4A7AB7)
val TertiaryBlue = Color(0xFF8BA9D1)
val DarkPrimaryBlue = Color(0xFF82A6D9)
val DarkSecondaryBlue = Color(0xFF5A8BCF)
val DarkTertiaryBlue = Color(0xFF336399)

// Emerald Green
val PrimaryEmerald = Color(0xFF059669)
val SecondaryEmerald = Color(0xFF10B981)
val TertiaryEmerald = Color(0xFF34D399)
val DarkPrimaryEmerald = Color(0xFF34D399)
val DarkSecondaryEmerald = Color(0xFF10B981)
val DarkTertiaryEmerald = Color(0xFF059669)

// Royal Purple (Design B2 Aurora Default)
val PrimaryPurple = Color(0xFF6D28D9)
val SecondaryPurple = Color(0xFF8B5CF6)
val TertiaryPurple = Color(0xFFA78BFA)
val DarkPrimaryPurple = Color(0xFFA78BFA)
val DarkSecondaryPurple = Color(0xFF8B5CF6)
val DarkTertiaryPurple = Color(0xFF6D28D9)

// Crimson Red
val PrimaryCrimson = Color(0xFFB91C1C)
val SecondaryCrimson = Color(0xFFDC2626)
val TertiaryCrimson = Color(0xFFEF4444)
val DarkPrimaryCrimson = Color(0xFFF87171)
val DarkSecondaryCrimson = Color(0xFFEF4444)
val DarkTertiaryCrimson = Color(0xFFB91C1C)

// Sunset Amber
val PrimaryAmber = Color(0xFFD97706)
val SecondaryAmber = Color(0xFFF59E0B)
val TertiaryAmber = Color(0xFFFBBF24)
val DarkPrimaryAmber = Color(0xFFFBBF24)
val DarkSecondaryAmber = Color(0xFFF59E0B)
val DarkTertiaryAmber = Color(0xFFD97706)

private data class AccentContainerPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color
)

private fun darkAccentPalette(accent: ColorAccent): AccentContainerPalette = when (accent) {
    ColorAccent.BLUE -> AccentContainerPalette(
        primary = DarkPrimaryBlue,
        secondary = DarkSecondaryBlue,
        tertiary = DarkTertiaryBlue,
        primaryContainer = Color(0xFF182C4E),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondaryContainer = Color(0xFF1B2742),
        onSecondaryContainer = Color(0xFFD6E4FF),
        tertiaryContainer = Color(0xFF15223B),
        onTertiaryContainer = Color(0xFFE0ECFF)
    )
    ColorAccent.EMERALD -> AccentContainerPalette(
        primary = DarkPrimaryEmerald,
        secondary = DarkSecondaryEmerald,
        tertiary = DarkTertiaryEmerald,
        primaryContainer = Color(0xFF113329),
        onPrimaryContainer = Color(0xFFD1FAE5),
        secondaryContainer = Color(0xFF142B26),
        onSecondaryContainer = Color(0xFFA7F3D0),
        tertiaryContainer = Color(0xFF122625),
        onTertiaryContainer = Color(0xFFD1FAE5)
    )
    ColorAccent.PURPLE -> AccentContainerPalette(
        primary = DarkPrimaryPurple,
        secondary = DarkSecondaryPurple,
        tertiary = DarkTertiaryPurple,
        primaryContainer = Color(0xFF2D1E52),
        onPrimaryContainer = Color(0xFFEDE9FE),
        secondaryContainer = Color(0xFF231C3D),
        onSecondaryContainer = Color(0xFFDDD6FE),
        tertiaryContainer = Color(0xFF1E1A36),
        onTertiaryContainer = Color(0xFFEDE9FE)
    )
    ColorAccent.CRIMSON -> AccentContainerPalette(
        primary = DarkPrimaryCrimson,
        secondary = DarkSecondaryCrimson,
        tertiary = DarkTertiaryCrimson,
        primaryContainer = Color(0xFF3E1621),
        onPrimaryContainer = Color(0xFFFEE2E2),
        secondaryContainer = Color(0xFF311622),
        onSecondaryContainer = Color(0xFFFECACA),
        tertiaryContainer = Color(0xFF281523),
        onTertiaryContainer = Color(0xFFFEE2E2)
    )
    ColorAccent.AMBER -> AccentContainerPalette(
        primary = DarkPrimaryAmber,
        secondary = DarkSecondaryAmber,
        tertiary = DarkTertiaryAmber,
        primaryContainer = Color(0xFF3B2610),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondaryContainer = Color(0xFF2F2215),
        onSecondaryContainer = Color(0xFFFDE68A),
        tertiaryContainer = Color(0xFF261E18),
        onTertiaryContainer = Color(0xFFFEF3C7)
    )
}

private fun lightAccentPalette(accent: ColorAccent): AccentContainerPalette = when (accent) {
    ColorAccent.BLUE -> AccentContainerPalette(
        primary = PrimaryBlue,
        secondary = SecondaryBlue,
        tertiary = TertiaryBlue,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF0F2547),
        secondaryContainer = Color(0xFFE5EDFF),
        onSecondaryContainer = Color(0xFF1A3A6B),
        tertiaryContainer = Color(0xFFEAF0FA),
        onTertiaryContainer = Color(0xFF182A4A)
    )
    ColorAccent.EMERALD -> AccentContainerPalette(
        primary = PrimaryEmerald,
        secondary = SecondaryEmerald,
        tertiary = TertiaryEmerald,
        primaryContainer = Color(0xFFD1FAE5),
        onPrimaryContainer = Color(0xFF064E3B),
        secondaryContainer = Color(0xFFE6F9F1),
        onSecondaryContainer = Color(0xFF065F46),
        tertiaryContainer = Color(0xFFECFDF5),
        onTertiaryContainer = Color(0xFF064E3B)
    )
    ColorAccent.PURPLE -> AccentContainerPalette(
        primary = PrimaryPurple,
        secondary = SecondaryPurple,
        tertiary = TertiaryPurple,
        primaryContainer = Color(0xFFEDE9FE),
        onPrimaryContainer = Color(0xFF2E1065),
        secondaryContainer = Color(0xFFF1ECFE),
        onSecondaryContainer = Color(0xFF4C1D95),
        tertiaryContainer = Color(0xFFF4F0FD),
        onTertiaryContainer = Color(0xFF2E1065)
    )
    ColorAccent.CRIMSON -> AccentContainerPalette(
        primary = PrimaryCrimson,
        secondary = SecondaryCrimson,
        tertiary = TertiaryCrimson,
        primaryContainer = Color(0xFFFEE2E2),
        onPrimaryContainer = Color(0xFF7F1D1D),
        secondaryContainer = Color(0xFFFEF0F0),
        onSecondaryContainer = Color(0xFF991B1B),
        tertiaryContainer = Color(0xFFFFF1F2),
        onTertiaryContainer = Color(0xFF7F1D1D)
    )
    ColorAccent.AMBER -> AccentContainerPalette(
        primary = PrimaryAmber,
        secondary = SecondaryAmber,
        tertiary = TertiaryAmber,
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondaryContainer = Color(0xFFFEF8DF),
        onSecondaryContainer = Color(0xFF92400E),
        tertiaryContainer = Color(0xFFFFFBEB),
        onTertiaryContainer = Color(0xFF78350F)
    )
}

fun getAppColorScheme(accent: ColorAccent, isDark: Boolean, isAmoled: Boolean): ColorScheme {
    val bg = if (isDark) {
        if (isAmoled) Color.Black else Color(0xFF0E1119)
    } else {
        Color(0xFFFAF9FD)
    }
    val surface = if (isDark) {
        if (isAmoled) Color.Black else Color(0xFF141824)
    } else {
        Color.White
    }
    val surfaceVariant = if (isDark) {
        if (isAmoled) Color(0xFF11141D) else Color(0xFF1C2130)
    } else {
        Color(0xFFEFEDF4)
    }
    val onBg = if (isDark) Color(0xFFF3F4F6) else Color(0xFF18191D)
    val onSurface = if (isDark) Color(0xFFF3F4F6) else Color(0xFF18191D)
    val onSurfaceVar = if (isDark) Color(0xFFA7B0C2) else Color(0xFF5A6072)

    return if (isDark) {
        val tokens = darkAccentPalette(accent)
        darkColorScheme(
            primary = tokens.primary,
            secondary = tokens.secondary,
            tertiary = tokens.tertiary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondaryContainer = tokens.secondaryContainer,
            onSecondaryContainer = tokens.onSecondaryContainer,
            tertiaryContainer = tokens.tertiaryContainer,
            onTertiaryContainer = tokens.onTertiaryContainer,
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVariant,
            surfaceContainerLowest = if (isAmoled) Color.Black else Color(0xFF090C14),
            surfaceContainerLow = if (isAmoled) Color(0xFF0D1017) else Color(0xFF141824),
            surfaceContainer = if (isAmoled) Color(0xFF11141D) else Color(0xFF181D2B),
            surfaceContainerHigh = if (isAmoled) Color(0xFF161A26) else Color(0xFF1C2130),
            surfaceContainerHighest = if (isAmoled) Color(0xFF1D2333) else Color(0xFF242B3E),
            onPrimary = Color(0xFF090F1E),
            onSecondary = Color(0xFF090F1E),
            onTertiary = Color(0xFF090F1E),
            onBackground = onBg,
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVar,
            outline = Color(0xFF333C52),
            outlineVariant = Color(0xFF252C3F)
        )
    } else {
        val tokens = lightAccentPalette(accent)
        lightColorScheme(
            primary = tokens.primary,
            secondary = tokens.secondary,
            tertiary = tokens.tertiary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondaryContainer = tokens.secondaryContainer,
            onSecondaryContainer = tokens.onSecondaryContainer,
            tertiaryContainer = tokens.tertiaryContainer,
            onTertiaryContainer = tokens.onTertiaryContainer,
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFAF9FD),
            surfaceContainer = Color(0xFFF5F3FA),
            surfaceContainerHigh = Color.White,
            surfaceContainerHighest = Color(0xFFEFEDF4),
            onPrimary = Color.White,
            onSecondary = Color.White,
            onTertiary = Color.White,
            onBackground = onBg,
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVar,
            outline = Color(0xFF949BB0),
            outlineVariant = Color(0xFFDFDBEC)
        )
    }
}
