package io.github.ambatucodedev.betah.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.ambatucodedev.betah.R

/*
 * Plus Jakarta Sans, bundled as one variable font (OFL, license in assets/licenses).
 * Each Font below sets the "wght" axis from its weight, so one file covers all four weights.
 */
val PlusJakartaSans: FontFamily = FontFamily(
    jakartaFont(FontWeight.Medium),
    jakartaFont(FontWeight.SemiBold),
    jakartaFont(FontWeight.Bold),
    jakartaFont(FontWeight.ExtraBold)
)

// The plain Font(resId, weight) overload sends no variation settings, so the file's default
// instance would draw at every weight. Pass "wght" explicitly.
@OptIn(ExperimentalTextApi::class)
private fun jakartaFont(weight: FontWeight) = Font(
    resId = R.font.plus_jakarta_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

private fun jakarta(
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    letterSpacing: Double = 0.0,
    fontFeatureSettings: String? = null
) = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    fontFeatureSettings = fontFeatureSettings
)

/**
 * The "v2/…" text styles in Figma. Read them with `BetahTheme.typography`.
 * Sizes are in sp so they follow the system font scale (PRD: readable at 200%).
 */
@Immutable
data class BetahTypography(
    /** 32/40, 800. Search hero title. */
    val display: TextStyle = jakarta(FontWeight.ExtraBold, 32, 40, letterSpacing = -0.5),
    /** 24/32, 700. Place name on Detail. */
    val headline: TextStyle = jakarta(FontWeight.Bold, 24, 32, letterSpacing = -0.25),
    /** 18/24, 700. Place name on a card, screen title. */
    val title: TextStyle = jakarta(FontWeight.Bold, 18, 24),
    /** 16/24, 500. Review quotes, input text. */
    val bodyLg: TextStyle = jakarta(FontWeight.Medium, 16, 24),
    /** 14/20, 500. Card body, helper text. */
    val body: TextStyle = jakarta(FontWeight.Medium, 14, 20),
    /** 14/20, 700. Buttons, chips. */
    val label: TextStyle = jakarta(FontWeight.Bold, 14, 20, letterSpacing = 0.1),
    /** 12/16, 600. Distance, price date, "Contoh". The smallest size in the app. */
    val caption: TextStyle = jakarta(FontWeight.SemiBold, 12, 16, letterSpacing = 0.2),
    /** 40/44, 800, tabular figures so "8/10" and "6/9" line up. Evidence numbers on Detail. */
    val numberXl: TextStyle = jakarta(
        FontWeight.ExtraBold,
        40,
        44,
        letterSpacing = -1.0,
        fontFeatureSettings = "tnum"
    )
)

internal val DefaultBetahTypography = BetahTypography()

/** Maps the Betah roles onto Material 3, so stock M3 components pick up the same type. */
internal val MaterialTypography: Typography = with(DefaultBetahTypography) {
    val base = Typography()
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = PlusJakartaSans),
        displayMedium = base.displayMedium.copy(fontFamily = PlusJakartaSans),
        displaySmall = numberXl,
        headlineLarge = display,
        headlineMedium = base.headlineMedium.copy(fontFamily = PlusJakartaSans),
        headlineSmall = headline,
        titleLarge = title,
        titleMedium = base.titleMedium.copy(fontFamily = PlusJakartaSans),
        titleSmall = base.titleSmall.copy(fontFamily = PlusJakartaSans),
        bodyLarge = bodyLg,
        bodyMedium = body,
        bodySmall = caption,
        labelLarge = label,
        // M3 sets these to 12 and 11 sp. Betah never goes below 12 sp.
        labelMedium = caption,
        labelSmall = caption
    )
}
