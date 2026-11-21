package com.planpareja.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class PlanParejaColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val heroContainer: Color,
    val softContainer: Color,
    val pillContainer: Color,
    val border: Color,
    val accent: Color,
    val accentAccessibleText: Color,
    val plumCard: Color,
    val plumCardVariant: Color,
    val onPlumText: Color,
    val onPlumMutedText: Color,
    val blushCard: Color,
    val blushBorder: Color,
    val blushCircle: Color,
    val proposalDot: Color,
    val warmBadge: Color,
    val warmBorder: Color,
    val goldStar: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val danger: Color,
    val dangerOnBlush: Color,
    val dangerContainer: Color
)

private val LightExtendedColors = PlanParejaColors(
    isDark = false,
    background = BackgroundLight,
    surface = SurfaceWhite,
    heroContainer = LavenderHero,
    softContainer = LavenderSoft,
    pillContainer = LavenderPill,
    border = LavenderBorder,
    accent = VioletPrimary,
    accentAccessibleText = VioletPrimaryDark,
    plumCard = PlumDark,
    plumCardVariant = PlumSurfaceVariant,
    onPlumText = SurfaceWhite,
    onPlumMutedText = TextOnDarkMuted,
    blushCard = BlushPinkCard,
    blushBorder = BlushPinkBorder,
    blushCircle = BlushPinkCircle,
    proposalDot = ProposalPinkDot,
    warmBadge = WarmCreamBadge,
    warmBorder = WarmCreamBorder,
    goldStar = GoldStar,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    danger = DangerRed,
    dangerOnBlush = DangerOnBlush,
    dangerContainer = DangerContainerLight
)

private val DarkExtendedColors = PlanParejaColors(
    isDark = true,
    background = BackgroundDark,
    surface = SurfaceDark,
    heroContainer = SurfaceElevatedDark,
    softContainer = SurfaceDark,
    pillContainer = SurfacePillDark,
    border = BorderDark,
    accent = VioletPrimary,
    accentAccessibleText = VioletAccentDark,
    plumCard = SurfaceElevatedDark,
    plumCardVariant = SurfacePillDark,
    onPlumText = TextPrimaryDark,
    onPlumMutedText = TextSecondaryDark,
    blushCard = BlushPinkCardDark,
    blushBorder = BlushPinkBorderDark,
    blushCircle = BlushPinkCircleDark,
    proposalDot = ProposalPinkDot,
    warmBadge = WarmCreamBadgeDark,
    warmBorder = WarmCreamBorderDark,
    goldStar = GoldStar,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textMuted = TextMutedDark,
    danger = DangerRedDark,
    dangerOnBlush = DangerRedDark,
    dangerContainer = DangerContainerDark
)

val LocalPlanParejaColors = staticCompositionLocalOf { LightExtendedColors }

private val BananiLightColorScheme = lightColorScheme(
    primary = VioletPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = LavenderPill,
    onPrimaryContainer = TextPrimary,
    secondary = PlumDark,
    onSecondary = SurfaceWhite,
    secondaryContainer = LavenderSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = BlushPinkCircle,
    onTertiary = TextPrimary,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = LavenderSoft,
    onSurfaceVariant = TextSecondary,
    outline = LavenderBorder,
    error = DangerRed,
    onError = SurfaceWhite,
    errorContainer = DangerContainerLight,
    onErrorContainer = DangerRed
)

private val BananiDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = SurfacePillDark,
    onPrimaryContainer = TextPrimaryDark,
    secondary = VioletAccentDark,
    onSecondary = BackgroundDark,
    secondaryContainer = SurfaceElevatedDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = BlushPinkCircleDark,
    onTertiary = TextPrimaryDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceElevatedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDark,
    error = DangerRedDark,
    onError = BackgroundDark,
    errorContainer = DangerContainerDark,
    onErrorContainer = DangerRedDark
)

object PlanParejaTheme {
    val colors: PlanParejaColors
        @Composable
        get() = LocalPlanParejaColors.current
}

@Composable
fun PlanParejaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BananiDarkColorScheme else BananiLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalPlanParejaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PlanParejaTypography,
            content = content
        )
    }
}
