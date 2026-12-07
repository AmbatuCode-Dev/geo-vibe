package io.github.ambatucodedev.betah.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/*
 * Source of truth: Figma file "Betah", variable collections
 * - "Warm & Cozy / Warna" (Light, Dark): the palette below.
 * - "Betah v2" (modes "Warm & Cozy", "Warm & Cozy Dark"): the semantic names in [BetahColors].
 * Keep both in sync with Figma. Change a value there first, then here.
 */

private object WarmCozyLight {
    val primary = Color(0xFF553722)
    val onPrimary = Color(0xFFFFFFFF)
    val primaryContainer = Color(0xFF6F4E37)
    val onPrimaryContainer = Color(0xFFEEC1A4)
    val secondary = Color(0xFF6D5B4F)
    val onSecondary = Color(0xFFFFFFFF)
    val secondaryContainer = Color(0xFFF7DECF)
    val onSecondaryContainer = Color(0xFF544339)
    val tertiary = Color(0xFF24434B)
    val onTertiary = Color(0xFFFFFFFF)
    val tertiaryContainer = Color(0xFF3C5A63)
    val onTertiaryContainer = Color(0xFFB0D0DB)
    val error = Color(0xFFBA1A1A)
    val onError = Color(0xFFFFFFFF)
    val errorContainer = Color(0xFFFFDAD6)
    val onErrorContainer = Color(0xFF93000A)
    val background = Color(0xFFFFF8F5)
    val onBackground = Color(0xFF1E1B19)
    val surface = Color(0xFFFFF8F5)
    val surfaceDim = Color(0xFFE1D8D5)
    val surfaceBright = Color(0xFFFFF8F5)
    val surfaceContainerLowest = Color(0xFFFFFFFF)
    val surfaceContainerLow = Color(0xFFFBF2EE)
    val surfaceContainer = Color(0xFFF5ECE8)
    val surfaceContainerHigh = Color(0xFFEFE6E3)
    val surfaceContainerHighest = Color(0xFFE9E1DD)
    val onSurface = Color(0xFF1E1B19)
    val surfaceVariant = Color(0xFFF1DFD6)
    val onSurfaceVariant = Color(0xFF50453E)
    val outline = Color(0xFF82746D)
    val outlineVariant = Color(0xFFD4C3BA)
    val inverseSurface = Color(0xFF34302D)
    val inverseOnSurface = Color(0xFFF8EFEB)
    val inversePrimary = Color(0xFFEABDA0)
    val scrim = Color(0xFF000000)

    // Added to Warm & Cozy on 7 Dec 2026; the original system had no warning color.
    val warning = Color(0xFF7A5900)
    val onWarning = Color(0xFFFFFFFF)
    val warningContainer = Color(0xFFFFEFC2)
    val onWarningContainer = Color(0xFF5C4300)

    // Not in Warm & Cozy. Value of "positive" in the Betah v2 collection.
    val positive = Color(0xFF1E7A4C)
}

private object WarmCozyDark {
    val primary = Color(0xFFEABDA0)
    val onPrimary = Color(0xFF452A16)
    val primaryContainer = Color(0xFF6F4E37)
    val onPrimaryContainer = Color(0xFFEEC1A4)
    val secondary = Color(0xFFDAC2B4)
    val onSecondary = Color(0xFF3C2D24)
    val secondaryContainer = Color(0xFF544339)
    val onSecondaryContainer = Color(0xFFC8B1A3)
    val tertiary = Color(0xFFACCCD6)
    val onTertiary = Color(0xFF15343D)
    val tertiaryContainer = Color(0xFF3C5A63)
    val onTertiaryContainer = Color(0xFFB0D0DB)
    val error = Color(0xFFFFB4AB)
    val onError = Color(0xFF690005)
    val errorContainer = Color(0xFF93000A)
    val onErrorContainer = Color(0xFFFFDAD6)
    val background = Color(0xFF161311)
    val onBackground = Color(0xFFE9E1DD)
    val surface = Color(0xFF161311)
    val surfaceDim = Color(0xFF161311)
    val surfaceBright = Color(0xFF3D3836)
    val surfaceContainerLowest = Color(0xFF110E0C)
    val surfaceContainerLow = Color(0xFF1E1B19)
    val surfaceContainer = Color(0xFF231F1D)
    val surfaceContainerHigh = Color(0xFF2D2927)
    val surfaceContainerHighest = Color(0xFF383431)
    val onSurface = Color(0xFFE9E1DD)
    val surfaceVariant = Color(0xFF50453E)
    val onSurfaceVariant = Color(0xFFD4C3BA)
    val outline = Color(0xFF9C8E86)
    val outlineVariant = Color(0xFF50453E)
    val inverseSurface = Color(0xFFE9E1DD)
    val inverseOnSurface = Color(0xFF34302D)
    val inversePrimary = Color(0xFF79573F)
    val scrim = Color(0xFF000000)

    val warning = Color(0xFFF5BF48)
    val onWarning = Color(0xFF402D00)
    val warningContainer = Color(0xFF5C4300)
    val onWarningContainer = Color(0xFFFFDF9E)

    val positive = Color(0xFF8CCFA4)
}

internal val LightColorScheme: ColorScheme = with(WarmCozyLight) {
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = scrim,
        surfaceBright = surfaceBright,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceDim = surfaceDim
    )
}

internal val DarkColorScheme: ColorScheme = with(WarmCozyDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = scrim,
        surfaceBright = surfaceBright,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceDim = surfaceDim
    )
}

/**
 * Betah's semantic colors, named like the "Betah v2" variables in Figma so a designer and a
 * developer can point at the same token. Read them with `BetahTheme.colors`.
 *
 * Some names come from the earlier amber direction and were kept when the team switched to the
 * Warm & Cozy palette: [amber] is now Warm & Cozy primary (brown in light, peach in dark).
 */
@Immutable
data class BetahColors(
    /** Main text and icons on [paper] and [card]. */
    val ink: Color,
    /** Hero and banner surface. Uses the M3 inverse pair, so it is light in dark mode. */
    val inkRaised: Color,
    /** Secondary text on [inkRaised]. */
    val onInkMuted: Color,
    /** Screen background. */
    val paper: Color,
    /** Card and chip surface. Also the text color on [inkRaised]. */
    val card: Color,
    /** Secondary text: distance, date, helper. */
    val muted: Color,
    /** Control borders. At least 3:1 against [card]. */
    val outline: Color,
    /** Dividers inside a card. Decorative only. */
    val divider: Color,
    /** Fill for the primary button, selected chip and selected pin. Never a text color. */
    val amber: Color,
    /** Soft fill: "Contoh" tag, Simulation ribbon. */
    val amberSoft: Color,
    /** Text and links on [amberSoft] and [card]. */
    val amberInk: Color,
    /** Text and icons on [amber]. */
    val onAmber: Color,
    /** Accent (pin, slider, link) on [inkRaised]. */
    val accentOnDark: Color,
    /** Positive evidence, "Buka sekarang". */
    val positive: Color,
    /** Negative evidence, destructive actions. */
    val negative: Color,
    /** Behind dialogs and sheets. Use at 50% alpha. Do not use [ink]: it is light in dark mode. */
    val scrim: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color
)

internal val LightBetahColors: BetahColors = with(WarmCozyLight) {
    BetahColors(
        ink = onSurface,
        inkRaised = inverseSurface,
        onInkMuted = inverseOnSurface,
        paper = background,
        card = surfaceContainerLowest,
        muted = onSurfaceVariant,
        outline = outline,
        divider = outlineVariant,
        amber = primary,
        amberSoft = secondaryContainer,
        amberInk = primary,
        onAmber = onPrimary,
        accentOnDark = inversePrimary,
        positive = positive,
        negative = error,
        scrim = scrim,
        warning = warning,
        onWarning = onWarning,
        warningContainer = warningContainer,
        onWarningContainer = onWarningContainer
    )
}

internal val DarkBetahColors: BetahColors = with(WarmCozyDark) {
    BetahColors(
        ink = onSurface,
        inkRaised = inverseSurface,
        onInkMuted = inverseOnSurface,
        paper = background,
        // surfaceContainerLowest is darker than the background in dark mode.
        card = surfaceContainer,
        muted = onSurfaceVariant,
        outline = outline,
        divider = outlineVariant,
        amber = primary,
        amberSoft = secondaryContainer,
        amberInk = primary,
        onAmber = onPrimary,
        accentOnDark = inversePrimary,
        positive = positive,
        negative = error,
        scrim = scrim,
        warning = warning,
        onWarning = onWarning,
        warningContainer = warningContainer,
        onWarningContainer = onWarningContainer
    )
}
