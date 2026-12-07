package io.github.ambatucodedev.betah.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalBetahColors = staticCompositionLocalOf { LightBetahColors }
private val LocalBetahTypography = staticCompositionLocalOf { DefaultBetahTypography }

/**
 * Betah theme: Warm & Cozy palette with the v2 type scale.
 *
 * Dynamic color is off on purpose: the palette is part of the brand, so wallpaper colors must
 * not replace it. Use [BetahTheme.colors] and [BetahTheme.typography] for Betah roles, and
 * [MaterialTheme] for stock M3 components, which read the same values.
 */
@Composable
fun BetahTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalBetahColors provides if (darkTheme) DarkBetahColors else LightBetahColors,
        LocalBetahTypography provides DefaultBetahTypography
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = MaterialTypography,
            shapes = BetahShapes,
            content = content
        )
    }
}

object BetahTheme {
    val colors: BetahColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBetahColors.current

    val typography: BetahTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalBetahTypography.current
}
